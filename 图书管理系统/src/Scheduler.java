import com.oocourse.library3.LibraryBookId;
import com.oocourse.library3.LibraryBookIsbn;
import com.oocourse.library3.LibraryBookState;
import com.oocourse.library3.LibraryMoveInfo;
import com.oocourse.library3.LibraryTrace;
import com.oocourse.library3.annotation.Trigger;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class Scheduler {
    private final Map<LibraryBookId, List<LibraryTrace>> idToTrace;
    private final BookShelf bs;
    private final HotBookShelf hbs;
    private final AppointmentOffice ao;
    private final ReturnOffice ro;
    private final ReadingRoom rr;

    private LocalDate todayDate;
    private final Set<LibraryBookIsbn> hotIsbn = new HashSet<>();

    public Scheduler(Map<LibraryBookIsbn, Integer> bookList,
        BookShelf bs, HotBookShelf hbs, AppointmentOffice ao,
        ReturnOffice ro, ReadingRoom rr) {
        idToTrace = new HashMap<>();
        for (LibraryBookIsbn isbn : bookList.keySet()) {
            int max = bookList.get(isbn);
            LibraryBookIsbn.Type type = isbn.getType();
            String uid = isbn.getUid();
            for (int i = 1; i <= max; i++) {
                String copyId = (i < 10) ? String.format("0%d", i) : String.valueOf(i);
                idToTrace.put(new LibraryBookId(type, uid, copyId), new ArrayList<>());
            }
        }
        this.bs = bs;
        this.hbs = hbs;
        this.ao = ao;
        this.ro = ro;
        this.rr = rr;
    }

    public void todayDate(LocalDate todayDate) {
        this.todayDate = todayDate;
    }

    public void addHotIsbn(LibraryBookIsbn isbn) {
        hotIsbn.add(isbn);
    }

    public List<LibraryTrace> getLibraryTrace(LibraryBookId id) {
        return idToTrace.get(id);
    }

    public List<LibraryMoveInfo> organizeBooksAfter() {
        List<LibraryMoveInfo> moveInfos = new ArrayList<>();
        Set<LibraryBookId> allRoIds = ro.getBooks().values().stream()
            .flatMap(Set::stream)
            .collect(Collectors.toCollection(HashSet::new));
        for (LibraryBookId id : allRoIds) {
            LibraryBookIsbn isbnKey = new LibraryBookIsbn(id.getType(), id.getUid());
            if (hotIsbn.contains(isbnKey)) {
                moveInfos.add(moveBook(ro, hbs, id, null));
            } else {
                moveInfos.add(moveBook(ro, bs, id, null));
            }
        }

        Set<LibraryBookId> allRrIds = rr.getBooks().values().stream()
            .flatMap(Set::stream)
            .collect(Collectors.toCollection(HashSet::new));
        for (LibraryBookId id : allRrIds) {
            moveInfos.add(moveBook(rr, hbs, id, null));
        }

        Set<LibraryBookId> hotIds = hotIsbn.stream()
            .map(bs.getBooks()::get)
            .filter(Objects::nonNull)
            .flatMap(Set::stream)
            .collect(Collectors.toSet());
        for (LibraryBookId id : hotIds) {
            moveInfos.add(moveBook(bs, hbs, id, null));
        }

        Set<LibraryBookId> ids = hbs.getBooks().entrySet().stream()
            .filter(e -> !hotIsbn.contains(e.getKey()))
            .map(Map.Entry::getValue)
            .filter(Objects::nonNull)
            .flatMap(Set::stream)
            .collect(Collectors.toSet());
        for (LibraryBookId id : ids) {
            moveInfos.add(moveBook(hbs, bs, id, null));
        }

        return moveInfos;
    }

    public List<LibraryMoveInfo> organizeBooksBefore() {
        List<LibraryMoveInfo> moveInfos = new ArrayList<>();

        Set<LibraryBookId> invaildIds = ao.clearInvaildAppointments(todayDate);
        for (LibraryBookId id : invaildIds) {
            LibraryBookIsbn isbnKey = new LibraryBookIsbn(id.getType(), id.getUid());
            if (hotIsbn.contains(isbnKey)) {
                moveInfos.add(moveBook(ao, hbs, id, null));
            } else {
                moveInfos.add(moveBook(ao, bs, id, null));
            }
        }

        Map<LibraryBookIsbn, Set<LibraryBookId>> bsBooks = bs.getBooks();
        Map<LibraryBookIsbn, Set<LibraryBookId>> hbsBooks = hbs.getBooks();
        Iterator<Map.Entry<String, Appointment>> iterator =
            ao.getAppointmentsIterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Appointment> entry = iterator.next();
            String userId = entry.getKey();
            Appointment appointment = entry.getValue();
            LibraryBookIsbn isbn = appointment.getIsbn();
            if (bsBooks.containsKey(isbn)) {
                Iterator<LibraryBookId> iteratorId = bsBooks.get(isbn).iterator();
                LibraryBookId id = iteratorId.next();
                iterator.remove();
                ao.handleAppointment(appointment, id, todayDate);
                moveInfos.add(moveBook(bs, ao, id, userId));
            } else if (hbsBooks.containsKey(isbn)) {
                Iterator<LibraryBookId> iteratorId = hbsBooks.get(isbn).iterator();
                LibraryBookId id = iteratorId.next();
                iterator.remove();
                ao.handleAppointment(appointment, id, todayDate);
                moveInfos.add(moveBook(hbs, ao, id, userId));
            }
        }

        hotIsbn.clear();
        rr.clear();
        return moveInfos;
    }

    @Trigger(from = "BookShelf", to =
        { "AppointmentOffice", "HotBookShelf", "User", "ReadingRoom" })
    @Trigger(from = "HotBookShelf", to =
        { "AppointmentOffice", "BookShelf", "User", "ReadingRoom" })
    @Trigger(from = "AppointmentOffice", to = { "HotBookShelf", "BookShelf", "User" })
    @Trigger(from = "ReturnOffice", to = { "HotBookShelf", "BookShelf" })
    @Trigger(from = "User", to = "ReturnOffice")
    @Trigger(from = "ReadingRoom", to = { "ReturnOffice", "HotBookShelf" })
    public void moveBook(BookContainer from, BookContainer to, LibraryBookId id) {
        from.takeOutBook(id);
        to.addInBook(id);
        LibraryBookState start = determineState(from);
        LibraryBookState end = determineState(to);
        LibraryTrace trace = new LibraryTrace(todayDate, start, end);
        idToTrace.computeIfAbsent(id, k -> new ArrayList<>()).add(trace);
    }

    public LibraryMoveInfo moveBook(BookContainer from, BookContainer to,
        LibraryBookId id, String userId) {
        moveBook(from, to, id);
        LibraryMoveInfo moveInfo;
        if (userId != null) {
            moveInfo = new LibraryMoveInfo(id, determineState(from), determineState(to), userId);
        } else {
            moveInfo = new LibraryMoveInfo(id, determineState(from), determineState(to));
        }
        return moveInfo;
    }

    private LibraryBookState determineState(BookContainer bc) {
        if (bc instanceof User) {
            return LibraryBookState.USER;
        } else if (bc instanceof BookShelf) {
            return LibraryBookState.BOOKSHELF;
        } else if (bc instanceof AppointmentOffice) {
            return LibraryBookState.APPOINTMENT_OFFICE;
        } else if (bc instanceof ReturnOffice) {
            return LibraryBookState.BORROW_RETURN_OFFICE;
        } else if (bc instanceof HotBookShelf) {
            return LibraryBookState.HOT_BOOKSHELF;
        } else if (bc instanceof ReadingRoom) {
            return LibraryBookState.READING_ROOM;
        } else {
            throw new RuntimeException("Error State !!!");
        }
    }

}

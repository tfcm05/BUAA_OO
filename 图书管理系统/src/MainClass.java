import static com.oocourse.library3.LibraryIO.PRINTER;
import static com.oocourse.library3.LibraryIO.SCANNER;

import com.oocourse.library3.LibraryBookId;
import com.oocourse.library3.LibraryBookIsbn;
import com.oocourse.library3.LibraryCloseCmd;
import com.oocourse.library3.LibraryCommand;
import com.oocourse.library3.LibraryMoveInfo;
import com.oocourse.library3.LibraryOpenCmd;
import com.oocourse.library3.LibraryQcsCmd;
import com.oocourse.library3.LibraryReqCmd;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MainClass {
    private static BookShelf bs;
    private static HotBookShelf hbs;
    private static AppointmentOffice ao;
    private static ReturnOffice ro;
    private static ReadingRoom rr;
    private static Map<String, User> users;
    private static Scheduler scheduler;

    public static void main(String[] args) {
        Map<LibraryBookIsbn, Integer> bookList = SCANNER.getInventory(); // 获取图书馆内所有书籍ISBN号及相应副本数
        bs = new BookShelf(bookList);
        hbs = new HotBookShelf();
        ao = new AppointmentOffice();
        ro = new ReturnOffice();
        rr = new ReadingRoom();
        users = new HashMap<>();
        scheduler = new Scheduler(bookList, bs, hbs, ao, ro, rr);
        while (true) {
            LibraryCommand command = SCANNER.nextCommand();
            if (command == null) { break; }
            handleCommand(command);
        }
    }

    public static void handleCommand(LibraryCommand command) {
        LocalDate todayDate = command.getDate(); // 今天的日期
        scheduler.todayDate(todayDate);
        if (command instanceof LibraryOpenCmd) { // 开馆
            List<LibraryMoveInfo> moveInfos = scheduler.organizeBooksBefore();
            PRINTER.move(todayDate, moveInfos);
        } else if (command instanceof LibraryCloseCmd) { // 闭馆
            List<LibraryMoveInfo> moveInfos = scheduler.organizeBooksAfter();
            PRINTER.move(todayDate, moveInfos);
        } else {
            if (command instanceof LibraryReqCmd) {
                LibraryReqCmd req = (LibraryReqCmd) command;
                LibraryReqCmd.Type type = req.getType(); // 指令对应的类型（查询/阅读/借阅/预约/还书/取书/归还）
                LibraryBookIsbn isbn = req.getBookIsbn(); // 指令对应的书籍ISBN号（type-uid）
                String userId = req.getStudentId(); // 指令对应的用户Id
                User user = users.computeIfAbsent(userId, User::new);  // 获取用户id对应的User
                switch (type) {
                    case QUERIED: // 查询
                        handleQueryBook(todayDate, req.getBookId());
                        break;
                    case BORROWED: // 借书
                        handleBorrow(todayDate, user, isbn, req);
                        break;
                    case ORDERED: // 预约
                        handleOrder(todayDate, user, isbn, req);
                        break;
                    case RETURNED: // 还书
                        handleReturn(todayDate, user, req.getBookId(), req);
                        break;
                    case PICKED: // 取书
                        handlePick(todayDate, user, isbn, req);
                        break;
                    case READ: // 读书
                        handleRead(todayDate, user, isbn, req);
                        break;
                    case RESTORED: // 还书（从阅览室还书）
                        handleRestore(user, req.getBookId(), req);
                        break;
                    default:
                        System.out.println("Error Type !!!");
                }
            } else {
                LibraryQcsCmd qcs = (LibraryQcsCmd) command;
                String userId = qcs.getStudentId(); // 指令对应的用户Id
                User user = users.computeIfAbsent(userId, User::new);  // 获取用户id对应的User
                handleQueryUser(todayDate, user, qcs);
            }
        }
    }

    public static void handleQueryBook(LocalDate todayDate, LibraryBookId bookId) {
        PRINTER.info(todayDate, bookId, scheduler.getLibraryTrace(bookId));
    }

    public static void handleQueryUser(LocalDate todayDate, User user, LibraryCommand qcs) {
        PRINTER.info(qcs, user.getScore(todayDate));
    }

    public static void handleBorrow(LocalDate todayDate, User user, LibraryBookIsbn isbn,
        LibraryCommand req) {
        if (isbn.isTypeA() ||
            !(bs.getBooks().containsKey(isbn) || hbs.getBooks().containsKey(isbn))) {
            PRINTER.reject(req);
        }
        else if (user.getScore(todayDate) >= 60 && ((isbn.isTypeB() && user.bempty())
            || (isbn.isTypeC() && user.cdiff(isbn)))) {
            LibraryBookId id;
            Iterator<LibraryBookId> iterator;
            if (bs.getBooks().containsKey(isbn)) {
                iterator = bs.getBooks().get(isbn).iterator();
                id = iterator.next();
                scheduler.moveBook(bs, user, id);
            } else {
                iterator = hbs.getBooks().get(isbn).iterator();
                id = iterator.next();
                scheduler.moveBook(hbs, user, id);
            }
            user.obtainBook(id, todayDate);
            scheduler.addHotIsbn(isbn);
            PRINTER.accept(req, id);
        } else {
            PRINTER.reject(req);
        }
    }

    public static void handleOrder(LocalDate todayDate, User user, LibraryBookIsbn isbn,
        LibraryCommand req) {
        if (isbn.isTypeA() || ao.isAppointed(user)) {
            PRINTER.reject(req);
        }
        else if (user.getScore(todayDate) >= 100 && ((isbn.isTypeB() && user.bempty()) ||
            (isbn.isTypeC() && user.cdiff(isbn)))) {
            ao.addAppointment(new Appointment(user, isbn));
            PRINTER.accept(req);
        } else {
            PRINTER.reject(req);
        }
    }

    public static void handleReturn(LocalDate todayDate, User user, LibraryBookId id,
        LibraryCommand req) {
        LibraryBookIsbn isbnKey = new LibraryBookIsbn(id.getType(), id.getUid());
        Set<LibraryBookId> ids = user.getBooks().get(isbnKey);
        if (ids != null && ids.contains(id)) {
            int overdue = user.isOverdue(id, todayDate);
            if (overdue > 0) {
                scheduler.moveBook(user, ro, id);
                user.changeScore(-5 * overdue);
                PRINTER.accept(req, "overdue");
            } else {
                scheduler.moveBook(user, ro, id);
                user.changeScore(+10);
                PRINTER.accept(req, "not overdue");
            }
        } else {
            PRINTER.reject(req);
        }
    }

    public static void handlePick(LocalDate todayDate, User user, LibraryBookIsbn isbn,
        LibraryCommand req) {
        if (!ao.isAppointmentHandled(user)) {
            PRINTER.reject(req);
        }
        else if ((isbn.isTypeB() && user.bempty())
            || (isbn.isTypeC() && user.cdiff(isbn))) {
            LibraryBookId id = ao.getIdHandled(user);
            LibraryBookIsbn isbnKey = new LibraryBookIsbn(id.getType(), id.getUid());
            if (isbnKey.equals(isbn)) {
                scheduler.moveBook(ao, user, id);
                user.obtainBook(id, todayDate);
                ao.completeAppointment(user);
                PRINTER.accept(req, id);
            } else {
                PRINTER.reject(req);
            }
        } else {
            PRINTER.reject(req);
        }
    }

    public static void handleRead(LocalDate todatyDate, User user, LibraryBookIsbn isbn,
        LibraryCommand req) {
        int score = user.getScore(todatyDate);
        if (rr.isHandled(user) ||
            !(bs.getBooks().containsKey(isbn) || hbs.getBooks().containsKey(isbn))) {
            PRINTER.reject(req);
        } else if ((isbn.isTypeA() && score >= 40) ||
            ((isbn.isTypeB() || isbn.isTypeC()) && score > 0)) {
            LibraryBookId id;
            Iterator<LibraryBookId> iterator;
            if (bs.getBooks().containsKey(isbn)) {
                iterator = bs.getBooks().get(isbn).iterator();
                id = iterator.next();
                rr.handleReadingLog(user, id);
                scheduler.moveBook(bs, rr, id);
            } else {
                iterator = hbs.getBooks().get(isbn).iterator();
                id = iterator.next();
                rr.handleReadingLog(user, id);
                scheduler.moveBook(hbs, rr, id);
            }
            scheduler.addHotIsbn(isbn);
            PRINTER.accept(req, id);
        } else {
            PRINTER.reject(req);
        }
    }

    public static void handleRestore(User user, LibraryBookId id, LibraryCommand req) {
        if (rr.isHandled(user) && rr.getHandledId(user).equals(id)) {
            rr.completeReadingLog(user);
            scheduler.moveBook(rr, ro, id);
            PRINTER.accept(req);
        } else {
            PRINTER.reject(req);
        }
    }
}

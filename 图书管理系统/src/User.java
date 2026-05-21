import com.oocourse.library3.LibraryBookId;
import com.oocourse.library3.LibraryBookIsbn;
import com.oocourse.library3.annotation.SendMessage;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

public class User extends BookContainer {
    private String userId;
    private boolean bempty;
    private int score = 100;

    private final Map<LibraryBookId, LocalDate> idToObtainDate = new HashMap<>();

    public User(String userId) {
        super();
        this.userId = userId;
        this.bempty = true;
    }

    public String getUserId() {
        return userId;
    }

    public boolean bempty() {
        return bempty;
    }

    public boolean cdiff(LibraryBookIsbn isbn) {
        if (!super.getBooks().containsKey(isbn)) {
            return true;
        }
        return false;
    }

    public void changeScore(int change) {
        score = Math.min(Math.max(score + change, 0), 180);
    }

    public int getScore(LocalDate todayDate) {
        if (score == 0) {
            return 0;
        }
        int result = score;
        for (Map.Entry<LibraryBookId, LocalDate> entry : idToObtainDate.entrySet()) {
            int limit = entry.getKey().isTypeB() ? 30 : 60;
            int overdue = todayDate.getDayOfYear() - entry.getValue().getDayOfYear() - limit;
            if (overdue > 0) {
                result = Math.max(result + (-5 * overdue), 0);
            }
        }
        return result;
    }

    public void obtainBook(LibraryBookId id, LocalDate todayDate) {
        idToObtainDate.put(id, todayDate);
    }

    public int isOverdue(LibraryBookId id, LocalDate todayDate) {
        int limit = id.isTypeB() ? 30 : 60;
        LocalDate obtainDate = idToObtainDate.get(id);
        return todayDate.getDayOfYear() - obtainDate.getDayOfYear() - limit;
    }

    @Override
    public void takeOutBook(LibraryBookId id) {
        super.takeOutBook(id);
        idToObtainDate.remove(id);
        if (id.isTypeB()) {
            bempty = true;
        }
    }

    @Override
    public void addInBook(LibraryBookId id) {
        super.addInBook(id);
        if (id.isTypeB()) {
            bempty = false;
        }
    }

    @SendMessage(from = "User", to = "AppointmentOffice")
    void orderNewBook() {}

    @SendMessage(from = "AppointmentOffice", to = "User")
    void getOrderedBook() {}

}

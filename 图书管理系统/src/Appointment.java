import com.oocourse.library3.LibraryBookId;
import com.oocourse.library3.LibraryBookIsbn;

import java.time.LocalDate;

public class Appointment {
    private User user;
    private LibraryBookIsbn isbn;
    private LocalDate startDate;

    public Appointment(User user, LibraryBookIsbn isbn) {
        this.user = user;
        this.isbn = isbn;
    }

    public void handleAppointment(LibraryBookId id, LocalDate startDate) {
        this.isbn = id;
        this.startDate = startDate;
    }

    public User getUser() {
        return user;
    }

    public LibraryBookIsbn getIsbn() {
        return isbn;
    }

    public int getStartDay() {
        return startDate.getDayOfYear();
    }
}

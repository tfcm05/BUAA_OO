import com.oocourse.library3.LibraryBookId;

public class ReadingLog {
    private User user;
    private LibraryBookId id;

    public ReadingLog(User user, LibraryBookId id) {
        this.user = user;
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public LibraryBookId getId() {
        return id;
    }
}

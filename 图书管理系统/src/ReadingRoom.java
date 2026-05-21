import com.oocourse.library3.LibraryBookId;

import java.util.HashMap;
import java.util.Map;

public class ReadingRoom extends BookContainer {
    private final Map<String, ReadingLog> userIdToReadingLog;

    public ReadingRoom() {
        super();
        userIdToReadingLog = new HashMap<>();
    }

    public boolean isHandled(User user) {
        String userId = user.getUserId();
        return userIdToReadingLog.containsKey(userId);
    }

    public LibraryBookId getHandledId(User user) {
        String userId = user.getUserId();
        return userIdToReadingLog.get(userId).getId();
    }

    public void handleReadingLog(User user, LibraryBookId id) {
        String userId = user.getUserId();
        userIdToReadingLog.put(userId, new ReadingLog(user, id));
    }

    public void completeReadingLog(User user) {
        String userId = user.getUserId();
        user.changeScore(+10);
        userIdToReadingLog.remove(userId);
    }

    public void clear() {
        for (ReadingLog readingLog : userIdToReadingLog.values()) {
            readingLog.getUser().changeScore(-10);
        }
        userIdToReadingLog.clear();
    }
}

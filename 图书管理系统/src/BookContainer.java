import com.oocourse.library3.LibraryBookId;
import com.oocourse.library3.LibraryBookIsbn;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class BookContainer {
    private final Map<LibraryBookIsbn, Set<LibraryBookId>> books;

    public BookContainer() {
        books = new HashMap<>();
    }

    public Map<LibraryBookIsbn, Set<LibraryBookId>> getBooks() {
        return books;
    }

    public void takeOutBook(LibraryBookId id) {
        LibraryBookIsbn isbn = new LibraryBookIsbn(id.getType(), id.getUid());
        books.computeIfPresent(isbn, (k, v) -> {
            v.remove(id);       // 移除指定元素
            return v.isEmpty() ? null : v;  // 若列表为空，返回null以删除键
        });
    }

    public void addInBook(LibraryBookId id) {
        LibraryBookIsbn isbn = new LibraryBookIsbn(id.getType(), id.getUid());
        books.computeIfAbsent(isbn, k -> new HashSet<>()).add(id);
    }
}

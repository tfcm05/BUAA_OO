import com.oocourse.library3.LibraryBookId;
import com.oocourse.library3.LibraryBookIsbn;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class BookShelf extends BookContainer {
    public BookShelf(Map<LibraryBookIsbn, Integer> bookList) {
        super();
        Map<LibraryBookIsbn, Set<LibraryBookId>> books = super.getBooks();
        for (LibraryBookIsbn isbn : bookList.keySet()) {
            int max = bookList.get(isbn);
            LibraryBookIsbn.Type type = isbn.getType();
            String uid = isbn.getUid();
            HashSet<LibraryBookId> temp = new HashSet<>();
            books.put(isbn, temp);
            for (int i = 1; i <= max; i++) {
                String copyId = (i < 10) ? String.format("0%d", i) : String.valueOf(i);
                temp.add(new LibraryBookId(type, uid, copyId));
            }
        }
    }

    public BookShelf() {
        super();
    }
}

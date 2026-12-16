package iterator.v1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.NoSuchElementException;

public class BookIteratorTest {

    @Test
    public void testIteratorTraversesAllElementsInOrder() {
        String[] books = {"Book A", "Book B", "Book C"};
        BookIterator iterator = new BookIterator(books, books.length);

        Assertions.assertTrue(iterator.hasNext());
        Assertions.assertEquals("Book A", iterator.next());
        Assertions.assertTrue(iterator.hasNext());
        Assertions.assertEquals("Book B", iterator.next());
        Assertions.assertTrue(iterator.hasNext());
        Assertions.assertEquals("Book C", iterator.next());
        Assertions.assertFalse(iterator.hasNext());
    }

    @Test
    public void testIteratorWithEmptyInput() {
        String[] books = new String[0];
        BookIterator iterator = new BookIterator(books, 0);

        Assertions.assertFalse(iterator.hasNext());
    }

    @Test
    public void testNextThrowsExceptionWhenNoMoreElements() {
        String[] books = {"Only One"};
        BookIterator iterator = new BookIterator(books, 1);

        iterator.next();
        Assertions.assertThrows(NoSuchElementException.class, () -> {
            iterator.next();
        });
    }
}

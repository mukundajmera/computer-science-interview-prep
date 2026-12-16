package iterator.v1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.NoSuchElementException;

public class ReverseBookIteratorTest {

    @Test
    public void testReverseIterationNormalCase() {
        String[] books = {"A", "B", "C"};
        Iterator<String> iterator = new ReverseBookIterator(books, 3);
        
        Assertions.assertTrue(iterator.hasNext());
        Assertions.assertEquals("C", iterator.next());
        Assertions.assertTrue(iterator.hasNext());
        Assertions.assertEquals("B", iterator.next());
        Assertions.assertTrue(iterator.hasNext());
        Assertions.assertEquals("A", iterator.next());
        Assertions.assertFalse(iterator.hasNext());
    }

    @Test
    public void testReverseIterationEmptyCollection() {
        String[] books = new String[0];
        Iterator<String> iterator = new ReverseBookIterator(books, 0);
        
        Assertions.assertFalse(iterator.hasNext());
    }

    @Test
    public void testNextThrowsExceptionWhenExhausted() {
        String[] books = {"A"};
        Iterator<String> iterator = new ReverseBookIterator(books, 1);
        
        iterator.next(); // Consume "A"
        Assertions.assertThrows(NoSuchElementException.class, () -> {
            iterator.next();
        });
    }
}

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import iterator.v1.*;

public class IteratorTest {

    @Test
    @DisplayName("Forward BookIterator iterates collection items in order")
    void testForwardBookIteration() {
        BookCollection collection = new BookCollection(3);
        collection.addBook("Book 1");
        collection.addBook("Book 2");

        Iterator<String> it = collection.createIterator();
        assertTrue(it.hasNext());
        assertEquals("Book 1", it.next());
        assertTrue(it.hasNext());
        assertEquals("Book 2", it.next());
        assertFalse(it.hasNext());
    }

    @Test
    @DisplayName("ReverseBookIterator iterates items from last to first")
    void testReverseBookIteration() {
        String[] books = {"Alpha", "Beta", "Gamma"};
        Iterator<String> reverse = new ReverseBookIterator(books);

        assertTrue(reverse.hasNext());
        assertEquals("Gamma", reverse.next());
        assertTrue(reverse.hasNext());
        assertEquals("Beta", reverse.next());
        assertTrue(reverse.hasNext());
        assertEquals("Alpha", reverse.next());
        assertFalse(reverse.hasNext());
    }

    @Test
    @DisplayName("Empty collection iterator hasNext returns false immediately")
    void testEmptyCollectionIterator() {
        BookCollection emptyCollection = new BookCollection(2);
        Iterator<String> it = emptyCollection.createIterator();
        assertFalse(it.hasNext());
    }
}

package iterator.v1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class BookCollectionTest {

    @Test
    public void testAddAndIterateBooks() {
        BookCollection collection = new BookCollection();
        collection.addBook("Book A");
        collection.addBook("Book B");
        
        Assertions.assertEquals(2, collection.size());
        
        Iterator<String> it = collection.createIterator();
        Assertions.assertTrue(it.hasNext());
        Assertions.assertEquals("Book A", it.next());
        Assertions.assertEquals("Book B", it.next());
        Assertions.assertFalse(it.hasNext());
    }

    @Test
    public void testEmptyCollectionHasNoElements() {
        BookCollection collection = new BookCollection();
        Assertions.assertEquals(0, collection.size());
        
        Iterator<String> it = collection.createIterator();
        Assertions.assertFalse(it.hasNext());
    }

    @Test
    public void testAddNullBookThrowsException() {
        BookCollection collection = new BookCollection();
        Assertions.assertThrows(NullPointerException.class, () -> {
            collection.addBook(null);
        });
    }
}

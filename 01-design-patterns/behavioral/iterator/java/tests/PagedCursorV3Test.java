import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import iterator.v3.PagedCursorIteratorDemo.*;

/**
 * Tests for the v3-advanced paged cursor iterator.
 */
public class PagedCursorV3Test {

    private PageFetcher<String> fetcher(List<String> data, List<String> calls) {
        return (cursor, pageSize) -> {
            calls.add(cursor);
            int start = cursor == null ? 0 : Integer.parseInt(cursor);
            if (start >= data.size()) {
                return new Page<>(List.of(), null);
            }
            int end = Math.min(start + pageSize, data.size());
            String next = end < data.size() ? String.valueOf(end) : null;
            return new Page<>(data.subList(start, end), next);
        };
    }

    @Test
    @DisplayName("Streams every item across pages with one fetch per page")
    void testStreamsAllItemsAcrossPages() {
        List<String> data = List.of("0", "1", "2", "3", "4", "5", "6");
        List<String> calls = new ArrayList<>();
        PagedCursorIterator<String> it = new PagedCursorIterator<>(fetcher(data, calls), 3);
        List<String> out = new ArrayList<>();
        while (it.hasNext()) {
            out.add(it.next());
        }
        assertEquals(data, out);
        // 7 items at page size 3 means 3 fetches: 3 + 3 + 1.
        assertEquals(3, calls.size());
        assertNull(calls.get(0));
        assertEquals("3", calls.get(1));
        assertEquals("6", calls.get(2));
    }

    @Test
    @DisplayName("Fetching is lazy: nothing is fetched until the first read")
    void testFetchingIsLazy() {
        List<String> calls = new ArrayList<>();
        PagedCursorIterator<String> it = new PagedCursorIterator<>(
                fetcher(List.of("a", "b", "c", "d"), calls), 2);
        assertEquals(0, calls.size());
        assertEquals("a", it.next());
        assertEquals("b", it.next());
        assertEquals(1, calls.size());
        assertEquals("c", it.next());
        assertEquals(2, calls.size());
    }

    @Test
    @DisplayName("An empty source yields nothing and next() throws")
    void testEmptySource() {
        List<String> calls = new ArrayList<>();
        PagedCursorIterator<String> it = new PagedCursorIterator<>(fetcher(List.of(), calls), 5);
        assertFalse(it.hasNext());
        assertThrows(NoSuchElementException.class, it::next);
        assertEquals(1, calls.size());
    }

    @Test
    @DisplayName("Invalid fetcher or page size is rejected")
    void testInvalidArgumentsRejected() {
        PageFetcher<String> f = fetcher(List.of(), new ArrayList<>());
        assertThrows(IllegalArgumentException.class, () -> new PagedCursorIterator<>(f, 0));
        assertThrows(IllegalArgumentException.class, () -> new PagedCursorIterator<String>(null, 3));
    }
}

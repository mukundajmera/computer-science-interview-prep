

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;

public class GapBufferV3Test {

    @Test
    public void testInsert() {
        GapBuffer gb = new GapBuffer(5);
        gb.insert(0, "Line 1");
        gb.insert(1, "Line 2");
        assertEquals(Arrays.asList("Line 1", "Line 2"), gb.getAll());
    }

    @Test
    public void testInsertMiddle() {
        GapBuffer gb = new GapBuffer(5);
        gb.insert(0, "Line 1");
        gb.insert(1, "Line 3");
        gb.insert(1, "Line 2"); // Insert between 1 and 3
        assertEquals(Arrays.asList("Line 1", "Line 2", "Line 3"), gb.getAll());
    }

    @Test
    public void testDelete() {
        GapBuffer gb = new GapBuffer(5);
        gb.insert(0, "A");
        gb.insert(1, "B");
        gb.insert(2, "C");
        gb.delete(1);
        assertEquals(Arrays.asList("A", "C"), gb.getAll());
    }

    @Test
    public void testReplace() {
        GapBuffer gb = new GapBuffer(5);
        gb.insert(0, "A");
        gb.insert(1, "B");
        gb.replace(1, "X");
        assertEquals(Arrays.asList("A", "X"), gb.getAll());
    }

    @Test
    public void testResize() {
        GapBuffer gb = new GapBuffer(2);
        gb.insert(0, "A");
        gb.insert(1, "B");
        gb.insert(2, "C"); // Trigger resize
        assertEquals(Arrays.asList("A", "B", "C"), gb.getAll());
    }

    @Test
    public void testRepeatedResizeKeepsOrder() {
        GapBuffer gb = new GapBuffer(1);
        for (int i = 0; i < 10; i++) {
            gb.insert(i, "L" + i); // several doublings from capacity 1
        }
        assertEquals(
                Arrays.asList("L0", "L1", "L2", "L3", "L4", "L5", "L6", "L7", "L8", "L9"),
                gb.getAll());
    }

    @Test
    public void testInsertOutOfRangeIsClamped() {
        GapBuffer gb = new GapBuffer(5);
        gb.insert(0, "B");
        gb.insert(99, "C");  // beyond the end: appends
        gb.insert(-3, "A");  // negative: inserts at the front
        assertEquals(Arrays.asList("A", "B", "C"), gb.getAll());
    }

    @Test
    public void testDeleteOutOfRangeIsIgnored() {
        GapBuffer gb = new GapBuffer(5);
        gb.insert(0, "A");

        gb.delete(5);  // beyond the last line
        gb.delete(-1); // negative

        assertEquals(Arrays.asList("A"), gb.getAll());
    }

    @Test
    public void testReplaceOutOfRangeIsIgnored() {
        GapBuffer gb = new GapBuffer(5);
        gb.insert(0, "A");

        gb.replace(5, "X");
        gb.replace(-1, "Y");

        assertEquals(Arrays.asList("A"), gb.getAll());
    }

    @Test
    public void testEmptyBuffer() {
        GapBuffer gb = new GapBuffer(3);
        assertTrue(gb.getAll().isEmpty());

        gb.delete(0); // deleting from an empty buffer is a no-op
        assertTrue(gb.getAll().isEmpty());
    }

    @Test
    public void testDeleteEverythingThenReuse() {
        GapBuffer gb = new GapBuffer(5);
        gb.insert(0, "A");
        gb.insert(1, "B");
        gb.delete(1);
        gb.delete(0);
        assertTrue(gb.getAll().isEmpty());

        gb.insert(0, "C");
        assertEquals(Arrays.asList("C"), gb.getAll());
    }

    @Test
    public void testReplaceAfterMiddleInsertTargetsTheRightLine() {
        GapBuffer gb = new GapBuffer(5);
        gb.insert(0, "A");
        gb.insert(1, "C");
        gb.insert(1, "B"); // move the gap into the middle
        gb.replace(2, "Z"); // replace a line that sits after the gap
        gb.replace(0, "Y"); // and one that sits before it
        assertEquals(Arrays.asList("Y", "B", "Z"), gb.getAll());
    }

    @Test
    public void testGapMovesRightAcrossInsertedLines() {
        GapBuffer gb = new GapBuffer(5);
        gb.insert(0, "A");
        gb.insert(1, "B");
        gb.insert(0, "X"); // gap moves left of A
        gb.insert(3, "Y"); // gap moves right across A and B
        assertEquals(Arrays.asList("X", "A", "B", "Y"), gb.getAll());
    }

    @Test
    public void testResizeWithGapClosedInTheMiddle() {
        GapBuffer gb = new GapBuffer(4);
        gb.insert(0, "A");
        gb.insert(1, "B");
        gb.insert(2, "C");
        gb.insert(1, "X"); // gap now closed in the middle of the buffer
        assertEquals(Arrays.asList("A", "X", "B", "C"), gb.getAll());

        gb.insert(2, "Y"); // forces a resize that must carry the tail over

        assertEquals(Arrays.asList("A", "X", "Y", "B", "C"), gb.getAll());
    }
}

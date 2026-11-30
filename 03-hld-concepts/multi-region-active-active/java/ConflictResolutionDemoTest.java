import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** Tests for the multi-region demo (mirrors test_conflict_resolution_demo.py). */
public class ConflictResolutionDemoTest {

    @Test
    public void lwwKeepsHighestTimestamp() {
        ConflictResolutionDemo.LWWRegister a = new ConflictResolutionDemo.LWWRegister("A");
        ConflictResolutionDemo.LWWRegister b = new ConflictResolutionDemo.LWWRegister("B");
        a.write("from-a", 200);
        b.write("from-b", 100);
        a.replicateTo(b);
        assertEquals("from-a", b.value);
        assertEquals(200, b.timestamp);
        // An older value arriving later is ignored.
        a.write("late-old", 150);
        assertEquals("from-a", a.value);
    }

    @Test
    public void lwwClockSkewSilentlyDropsNewerWrite() {
        // THEORY.md: if A's clock runs ahead, A's older write overwrites
        // B's newer one. B writes at true t=100; A wrote 10ms earlier but
        // its clock is 50ms ahead, stamping 140.
        ConflictResolutionDemo.LWWRegister a = new ConflictResolutionDemo.LWWRegister("A");
        ConflictResolutionDemo.LWWRegister b = new ConflictResolutionDemo.LWWRegister("B");
        a.write("stale-write", 140);  // causally older
        b.write("newer-write", 100);  // causally newer
        a.replicateTo(b);
        assertEquals("stale-write", b.value);  // data lost to skew
    }

    @Test
    public void crdtCountersConvergeAndSurviveDuplicates() {
        // G-Counter: order and duplicate merges do not change the total.
        ConflictResolutionDemo.GCounter a = new ConflictResolutionDemo.GCounter("A");
        ConflictResolutionDemo.GCounter b = new ConflictResolutionDemo.GCounter("B");
        ConflictResolutionDemo.GCounter c = new ConflictResolutionDemo.GCounter("C");
        a.increment(3);
        b.increment(4);
        c.increment(1);
        a.merge(b);
        a.merge(c);
        c.merge(a);
        c.merge(b);   // different order
        b.merge(a);
        b.merge(c);
        b.merge(a);   // duplicate delivery
        assertEquals(8, a.value());
        assertEquals(8, b.value());
        assertEquals(8, c.value());
        // PN-Counter: presence-style counts support decrements.
        ConflictResolutionDemo.PNCounter pn = new ConflictResolutionDemo.PNCounter("A");
        pn.increment(5);
        pn.decrement(2);
        ConflictResolutionDemo.PNCounter peer = new ConflictResolutionDemo.PNCounter("B");
        peer.increment(1);
        pn.merge(peer);
        assertEquals(4, pn.value());
    }
}

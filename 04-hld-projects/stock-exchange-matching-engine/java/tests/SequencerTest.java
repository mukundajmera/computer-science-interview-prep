package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class SequencerTest {

    @Test
    public void testSequencerIncrementsCorrectly() {
        Sequencer sequencer = new Sequencer(100);
        Assertions.assertEquals(101, sequencer.next());
        Assertions.assertEquals(102, sequencer.next());
        Assertions.assertEquals(102, sequencer.current());
    }

    @Test
    public void testAdvanceToBoundaryCondition() {
        Sequencer sequencer = new Sequencer(0);
        // Advance to a value higher than current
        sequencer.advanceTo(50);
        Assertions.assertEquals(50, sequencer.current());
        
        // Advance to a value lower than current (should not move backward)
        sequencer.advanceTo(10);
        Assertions.assertEquals(50, sequencer.current());
        
        // Next should continue from the advanced value
        Assertions.assertEquals(51, sequencer.next());
    }

    @Test
    public void testDefaultConstructorStartsAtZero() {
        Sequencer sequencer = new Sequencer();
        Assertions.assertEquals(0, sequencer.current());
        Assertions.assertEquals(1, sequencer.next());
    }
}

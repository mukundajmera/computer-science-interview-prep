package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class FailoverSequencerTest {

    @Test
    public void testPrimarySequencingNormalCase() {
        FailoverSequencer sequencer = new FailoverSequencer(100);
        Assertions.assertEquals(101, sequencer.primaryNext());
        Assertions.assertEquals(102, sequencer.primaryNext());
    }

    @Test
    public void testStandbyFencedUntilPromotion() {
        FailoverSequencer sequencer = new FailoverSequencer(0);
        Assertions.assertThrows(FailoverSequencer.SequencerFencedException.class, () -> {
            sequencer.standbyNext();
        });
        
        sequencer.failover(50);
        Assertions.assertEquals(51, sequencer.standbyNext());
    }

    @Test
    public void testFailoverFencesPrimaryAndIncrementsCount() {
        FailoverSequencer sequencer = new FailoverSequencer(0);
        sequencer.primaryNext();
        
        sequencer.failover(10);
        
        Assertions.assertEquals(1, sequencer.getFailovers());
        Assertions.assertThrows(FailoverSequencer.SequencerFencedException.class, () -> {
            sequencer.primaryNext();
        });
        
        Assertions.assertThrows(FailoverSequencer.SequencerFencedException.class, () -> {
            sequencer.failover(20);
        });
    }
}

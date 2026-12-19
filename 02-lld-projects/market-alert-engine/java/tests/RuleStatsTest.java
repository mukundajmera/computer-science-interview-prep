import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class RuleStatsTest {

    @Test
    public void testDefaultConstructorInitializesValues() {
        RuleStats stats = new RuleStats();
        Assertions.assertEquals(0, stats.getTriggerCount());
        Assertions.assertEquals(0, stats.getSuppressedCount());
        Assertions.assertEquals(0, stats.getSinkFailures());
        Assertions.assertEquals(-1, stats.getLastTriggerTime());
    }

    @Test
    public void testIncrementMethodsUpdateState() {
        RuleStats stats = new RuleStats();
        stats.incrementTriggerCount(1000L);
        stats.incrementSuppressedCount();
        stats.incrementSinkFailures();
        
        Assertions.assertEquals(1, stats.getTriggerCount());
        Assertions.assertEquals(1, stats.getSuppressedCount());
        Assertions.assertEquals(1, stats.getSinkFailures());
        Assertions.assertEquals(1000L, stats.getLastTriggerTime());
    }

    @Test
    public void testParameterizedConstructorSetsValues() {
        RuleStats stats = new RuleStats(5, 2, 1, 5000L);
        
        Assertions.assertEquals(5, stats.getTriggerCount());
        Assertions.assertEquals(2, stats.getSuppressedCount());
        Assertions.assertEquals(1, stats.getSinkFailures());
        Assertions.assertEquals(5000L, stats.getLastTriggerTime());
    }
}

package v1_basic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class CronParserTest {

    @Test
    void testNextExecutionTimeNormal() {
        // 2021-01-01 00:00:00 UTC
        long after = 1609459200000L;
        // Cron expression for every minute
        long next = CronParser.getNextExecutionTime("* * * * *", after);
        // Expected: 2021-01-01 00:01:00 UTC = 1609459260000L
        Assertions.assertEquals(1609459260000L, next);
        Assertions.assertTrue(next > after);
    }

    @Test
    void testInvalidCronExpressionThrowsException() {
        // Invalid cron expression (only 4 parts)
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            CronParser.getNextExecutionTime("* * * *", 0L);
        });
    }

    @Test
    void testNoExecutionTimeFoundThrowsException() {
        // Feb 31st never happens, so it will search for 5 years and fail
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            CronParser.getNextExecutionTime("0 0 31 2 *", 1609459200000L);
        });
    }
}

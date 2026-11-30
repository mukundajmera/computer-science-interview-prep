package idgen.v3;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

public class SnowflakeTest {

    @Test
    public void testIdsAreUniqueAcrossMany() throws Exception {
        Snowflake snowflake = new Snowflake(1);
        Set<Long> seen = new HashSet<>();
        for (int i = 0; i < 5000; i++) {  // spans same-millisecond sequence rollovers
            assertTrue(seen.add(snowflake.nextId()));
        }
    }

    @Test
    public void testIdsAreMonotonic() throws Exception {
        Snowflake snowflake = new Snowflake(1);
        long prev = -1;
        for (int i = 0; i < 1000; i++) {
            long id = snowflake.nextId();
            assertTrue(id > prev);
            prev = id;
        }
    }

    @Test
    public void testWorkerIdBitsAreEncoded() throws Exception {
        long id = new Snowflake(7).nextId();
        assertEquals(7, (id >> 12) & 0x3FF);  // worker id occupies bits 12..21
    }

    @Test
    public void testDifferentWorkersProduceDifferentIds() throws Exception {
        Set<Long> seen = new HashSet<>();
        seen.add(new Snowflake(1).nextId());
        assertTrue(seen.add(new Snowflake(2).nextId()));
    }
}

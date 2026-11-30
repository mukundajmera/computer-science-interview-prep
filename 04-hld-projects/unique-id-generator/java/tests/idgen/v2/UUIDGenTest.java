package idgen.v2;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

public class UUIDGenTest {

    @Test
    public void testNextIdNotNull() {
        assertNotNull(new UUIDGen().nextId());
    }

    @Test
    public void testConsecutiveIdsDiffer() {
        UUIDGen gen = new UUIDGen();
        assertNotEquals(gen.nextId(), gen.nextId());
    }

    @Test
    public void testVersion4() {
        assertEquals(4, new UUIDGen().nextId().version());
    }

    @Test
    public void testUniqueAcrossMany() {
        UUIDGen gen = new UUIDGen();
        Set<UUID> seen = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            assertTrue(seen.add(gen.nextId()));
        }
    }
}

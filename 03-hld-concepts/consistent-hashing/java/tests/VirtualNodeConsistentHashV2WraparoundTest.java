import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.TreeMap;

/**
 * Pins the wrap-around path of VirtualNodeConsistentHash.getServer: a key
 * whose hash is past the last virtual node on the ring must be served by the
 * ring's first entry, and a key below the last position must use the ceiling
 * entry. Ring and hash are private, so positions are read via reflection.
 */
public class VirtualNodeConsistentHashV2WraparoundTest {

    @SuppressWarnings("unchecked")
    private static TreeMap<Long, String> ringOf(VirtualNodeConsistentHash ch) throws Exception {
        Field f = VirtualNodeConsistentHash.class.getDeclaredField("ring");
        f.setAccessible(true);
        return (TreeMap<Long, String>) f.get(ch);
    }

    private static long hashOf(VirtualNodeConsistentHash ch, String key) throws Exception {
        Method m = VirtualNodeConsistentHash.class.getDeclaredMethod("hash", String.class);
        m.setAccessible(true);
        return (Long) m.invoke(ch, key);
    }

    @Test
    public void keyPastLastVirtualNodeWrapsToFirstEntry() throws Exception {
        VirtualNodeConsistentHash ch = new VirtualNodeConsistentHash(1);
        ch.addServer("alpha");
        ch.addServer("beta");
        TreeMap<Long, String> ring = ringOf(ch);
        assertEquals(2, ring.size());

        String key = null;
        for (int i = 0; i < 100000; i++) {
            String candidate = "wrap-candidate-" + i;
            if (hashOf(ch, candidate) > ring.lastKey()) {
                key = candidate;
                break;
            }
        }
        assertNotNull(key);

        // hash(key) is past every ring position, so ceilingEntry is null and
        // the lookup must wrap to the first entry on the ring.
        assertEquals(ring.firstEntry().getValue(), ch.getServer(key));
        assertNotEquals(ring.lastEntry().getValue(), ch.getServer(key));
    }

    @Test
    public void keyBelowLastVirtualNodeUsesCeilingEntry() throws Exception {
        VirtualNodeConsistentHash ch = new VirtualNodeConsistentHash(1);
        ch.addServer("alpha");
        ch.addServer("beta");
        TreeMap<Long, String> ring = ringOf(ch);

        for (int i = 0; i < 100000; i++) {
            String candidate = "mid-candidate-" + i;
            long h = hashOf(ch, candidate);
            Map.Entry<Long, String> ceil = ring.ceilingEntry(h);
            if (ceil != null && !ceil.getKey().equals(ring.firstKey())) {
                // A key with a real ceiling entry must be served by that
                // entry, not by the wrap-around fallback.
                assertEquals(ceil.getValue(), ch.getServer(candidate));
                return;
            }
        }
        fail("no candidate key found below a ring position");
    }
}

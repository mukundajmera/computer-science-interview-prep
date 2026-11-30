package keyvaluestore;

import org.junit.Test;
import static org.junit.Assert.*;

public class KVStoreV1Test {
    @Test
    public void putGet() {
        LSMStore store = new LSMStore();
        store.put("k1", "v1");
        assertEquals("v1", store.get("k1"));
    }

    @Test
    public void overwrite() {
        LSMStore store = new LSMStore();
        store.put("k1", "v1");
        store.put("k1", "v2");
        assertEquals("v2", store.get("k1"));
    }

    @Test
    public void notFound() {
        LSMStore store = new LSMStore();
        assertNull(store.get("k2"));
    }

    @Test
    public void walAppend() {
        LSMStore store = new LSMStore();
        store.put("k1", "v1");
        assertEquals(1, store.wal.entries.size());
        assertEquals("k1", store.wal.entries.get(0).getKey());
        assertEquals("v1", store.wal.entries.get(0).getValue());
    }

    @Test
    public void multiplePuts() {
        LSMStore store = new LSMStore();
        for (int i = 0; i < 10; i++) store.put("k" + i, "v" + i);
        assertEquals("v5", store.get("k5"));
    }

    @Test
    public void walMultiple() {
        LSMStore store = new LSMStore();
        for (int i = 0; i < 5; i++) store.put("k" + i, "v" + i);
        assertEquals(5, store.wal.entries.size());
    }
}

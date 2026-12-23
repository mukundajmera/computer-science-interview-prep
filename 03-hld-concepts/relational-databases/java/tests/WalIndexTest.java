package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.ArrayList;

public class WalIndexTest {

    @Test
    public void testPutAndRetrieveData() {
        WalIndex index = new WalIndex();
        index.put(1, "apple");
        index.put(2, "banana");
        
        Assertions.assertEquals("apple", index.get(1));
        Assertions.assertEquals("banana", index.get(2));
        Assertions.assertEquals(2, index.size());
    }

    @Test
    public void testRangeScanOnEmptyIndex() {
        WalIndex index = new WalIndex();
        List<Map.Entry<Integer, String>> results = index.rangeScan(0, 10);
        
        Assertions.assertEquals(0, results.size());
    }

    @Test
    public void testRecoveryWithCorruptedLogRecord() {
        WalIndex index = new WalIndex();
        index.put(1, "data");
        
        WalIndex.CrashState state = index.crashState();
        List<String> corruptedLog = new ArrayList<>(state.log);
        corruptedLog.add("invalid_record_format");
        
        WalIndex recovered = WalIndex.recover(state.snapshot, state.snapshotLsn, corruptedLog);
        
        // Should stop at the corrupted record, keeping only the valid one
        Assertions.assertEquals(1, recovered.size());
        Assertions.assertEquals("data", recovered.get(1));
        Assertions.assertEquals(1, recovered.lastLsn());
    }
}

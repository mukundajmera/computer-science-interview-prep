package v3_optimized;

import java.util.List;
import java.util.Map;

public class Demo {
    public static void main(String[] args) {
        System.out.println("WAL Index Demo (v3)");
        WalIndex index = new WalIndex();
        for (int i = 1; i <= 5; i++) {
            index.put(i, "row_" + i);
        }
        index.checkpoint();
        index.put(6, "row_6");
        index.delete(2);
        System.out.println("Log records since checkpoint: " + index.logCopy().size());

        WalIndex.CrashState crash = index.crashState();
        WalIndex back = WalIndex.recover(crash.snapshot, crash.snapshotLsn, crash.log);
        System.out.println("Recovered last LSN: " + back.lastLsn());
        List<Map.Entry<Integer, String>> all = back.rangeScan(0, 100);
        for (Map.Entry<Integer, String> e : all) {
            System.out.println("  " + e.getKey() + " -> " + e.getValue());
        }
    }
}

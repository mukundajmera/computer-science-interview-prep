import java.util.HashMap;
import java.util.Map;

public class Demo {
    public static void main(String[] args) {
        InnoDBEngineSimulator engine = new InnoDBEngineSimulator();

        System.out.println("Starting Transaction 1");
        int tx1 = engine.startTransaction();

        Map<String, Object> data = new HashMap<>();
        data.put("name", "Alice");
        data.put("balance", 100);

        engine.write(tx1, 1, data);
        engine.commit(tx1);
        System.out.println("Transaction 1 committed. Data: " + engine.read(tx1, 1));

        System.out.println("Starting Transaction 2");
        int tx2 = engine.startTransaction();
        System.out.println("Transaction 2 sees: " + engine.read(tx2, 1));

        System.out.println("Starting Transaction 3");
        int tx3 = engine.startTransaction();

        Map<String, Object> update = new HashMap<>();
        update.put("name", "Alice");
        update.put("balance", 200);

        engine.write(tx3, 1, update);

        System.out.println("Transaction 2 sees (Snapshot): " + engine.read(tx2, 1));
        System.out.println("Transaction 3 sees (Own Write): " + engine.read(tx3, 1));

        engine.commit(tx3);
        System.out.println("Transaction 3 committed.");

        System.out.println("Transaction 2 still sees (Snapshot Isolation): " + engine.read(tx2, 1));
        engine.commit(tx2);

        System.out.println("\nREAD COMMITTED sees each new commit; REPEATABLE READ keeps its snapshot:");
        int rcReader = engine.startTransaction("READ COMMITTED");
        int rrReader = engine.startTransaction();
        System.out.println("before: RC=" + engine.read(rcReader, 1) + " RR=" + engine.read(rrReader, 1));
        int writer2 = engine.startTransaction();
        java.util.Map<String, Object> update2 = new java.util.HashMap<>();
        update2.put("val", 999);
        engine.write(writer2, 1, update2);
        engine.commit(writer2);
        System.out.println("after:  RC=" + engine.read(rcReader, 1) + " RR=" + engine.read(rrReader, 1));

        System.out.println("\nCrash recovery: committed writes survive, uncommitted writes are lost:");
        int lost = engine.startTransaction();
        java.util.Map<String, Object> uncommitted = new java.util.HashMap<>();
        uncommitted.put("val", -1);
        engine.write(lost, 4, uncommitted); // never committed
        engine.recover(); // simulated crash: buffer pool is gone, redo log is replayed
        System.out.println("after recover: row 1=" + engine.read(engine.startTransaction(), 1));
        System.out.println("uncommitted row 4 present on disk: " + engine.diskStorage.containsKey(4));
    }
}
import java.util.*;

public class Demo {
    private static Map<String, Object> row(int id, int bal) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", id);
        m.put("bal", bal);
        return m;
    }

    public static void main(String[] args) {
        TransactionalEngine db = new TransactionalEngine();
        db.createTable(new TransactionalEngine.Table("acct", Arrays.asList(
                new TransactionalEngine.Column("id", Integer.class, true, true),
                new TransactionalEngine.Column("bal", Integer.class, false, false))));
        db.insert("acct", row(1, 100));
        db.insert("acct", row(2, 100));

        db.begin();
        Map<String, Object> debit = new HashMap<>();
        debit.put("bal", 40);
        db.update("acct", r -> (int) r.get("id") == 1, debit);
        System.out.println("Inside the transaction: " + db.select("acct", null).size() + " rows");
        db.rollback();
        System.out.println("After rollback, account 1 has " + db.select("acct", r -> (int) r.get("id") == 1).get(0).get("bal"));
    }
}

import java.util.*;

public class Demo {
    public static void main(String[] args) {
        IndexedQueryEngine db = new IndexedQueryEngine();
        db.createTable(new IndexedQueryEngine.Table("users", Arrays.asList(
                new IndexedQueryEngine.Column("id", Integer.class, true, true),
                new IndexedQueryEngine.Column("city", String.class, false, false))));
        String[] cities = {"Pune", "Delhi", "Goa", "Pune"};
        for (int i = 0; i < 1000; i++) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", i);
            row.put("city", cities[i % cities.length]);
            db.insert("users", row);
        }
        IndexedQueryEngine.Table users = db.table("users");

        db.selectEq("users", "city", "Goa");
        System.out.println("Scan rows touched: " + users.getRowsScanned());

        db.createIndex("users", "city");
        users.resetRowsScanned();
        List<Map<String, Object>> goa = db.selectEq("users", "city", "Goa");
        System.out.println("Index rows touched: " + users.getRowsScanned() + " for " + goa.size() + " matches");
    }
}

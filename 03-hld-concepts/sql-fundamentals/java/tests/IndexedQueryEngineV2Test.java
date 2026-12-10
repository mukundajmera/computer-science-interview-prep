import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

public class IndexedQueryEngineV2Test {

    private static Map<String, Object> row(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    private static IndexedQueryEngine db(int n) {
        IndexedQueryEngine db = new IndexedQueryEngine();
        db.createTable(new IndexedQueryEngine.Table("users", Arrays.asList(
                new IndexedQueryEngine.Column("id", Integer.class, true, true),
                new IndexedQueryEngine.Column("email", String.class, false, true),
                new IndexedQueryEngine.Column("city", String.class, false, false),
                new IndexedQueryEngine.Column("age", Integer.class, false, false))));
        for (int i = 0; i < n; i++) {
            db.insert("users", row("id", i, "email", "u" + i + "@x", "city", i % 2 == 1 ? "A" : "B", "age", 20 + i));
        }
        return db;
    }

    private static List<Object> ids(List<Map<String, Object>> rows) {
        List<Object> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            out.add(r.get("id"));
        }
        return out;
    }

    @Test
    public void indexLookupScansOnlyMatchesInScanOrder() {
        IndexedQueryEngine db = db(6);
        IndexedQueryEngine.Table t = db.table("users");
        List<Map<String, Object>> scan = db.selectEq("users", "city", "A");
        assertEquals(6, t.getRowsScanned());
        db.createIndex("users", "city");
        t.resetRowsScanned();
        assertEquals(scan, db.selectEq("users", "city", "A"));
        assertEquals(Arrays.asList(1, 3, 5), ids(scan));
        assertEquals(3, t.getRowsScanned());
        t.resetRowsScanned();
        assertTrue(db.selectEq("users", "city", "Z").isEmpty());
        assertEquals(0, t.getRowsScanned());
    }

    @Test
    public void uniqueLookupIsSingleRow() {
        IndexedQueryEngine db = db(6);
        db.table("users").resetRowsScanned();
        List<Map<String, Object>> r = db.selectEq("users", "id", 4);
        assertEquals(row("id", 4, "email", "u4@x", "city", "B", "age", 24), r.get(0));
        assertEquals(1, db.table("users").getRowsScanned());
    }

    @Test
    public void indexMaintainedOnUpdateAndDelete() {
        IndexedQueryEngine db = db(6);
        db.createIndex("users", "city");
        db.update("users", r -> (int) r.get("id") == 1, row("city", "B"));
        assertEquals(Arrays.asList(0, 1, 2, 4), ids(db.selectEq("users", "city", "B")));
        assertEquals(Arrays.asList(3, 5), ids(db.selectEq("users", "city", "A")));
        db.delete("users", r -> (int) r.get("id") == 3 || (int) r.get("id") == 5);
        assertTrue(db.selectEq("users", "city", "A").isEmpty());
        assertEquals(4, db.table("users").size());
        assertEquals(1, db.table("users").indexKeyCount("city"));
        assertEquals(0, db.table("users").indexKeyCount("age"));
    }

    @Test
    public void createAndDropIndex() {
        IndexedQueryEngine db = db(6);
        IndexedQueryEngine.Table t = db.table("users");
        assertFalse(t.hasIndex("age"));
        db.createIndex("users", "age");
        assertTrue(t.hasIndex("age"));
        t.resetRowsScanned();
        assertEquals(Arrays.asList(2), ids(db.selectEq("users", "age", 22)));
        assertEquals(1, t.getRowsScanned());
        db.createIndex("users", "age");
        t.dropIndex("age");
        assertFalse(t.hasIndex("age"));
        t.dropIndex("age");
        Exception e = assertThrows(IllegalArgumentException.class, () -> t.dropIndex("email"));
        assertEquals("Cannot drop index on unique column 'email'", e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> db.createIndex("users", "nope"));
        assertEquals("Unknown column 'nope'", e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> db.selectEq("users", "nope", 1));
        assertEquals("Unknown column 'nope'", e.getMessage());
    }

    @Test
    public void constraintsUseTheIndex() {
        IndexedQueryEngine db = db(2);
        Exception e = assertThrows(IllegalArgumentException.class,
                () -> db.insert("users", row("id", 9, "email", "u0@x")));
        assertEquals("Unique constraint failed for column 'email'", e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> db.insert("users", row("email", "n@x")));
        assertEquals("Primary key 'id' cannot be null", e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> db.insert("users", row("id", "9")));
        assertEquals("Column 'id' expects Integer, got String", e.getMessage());
        db.insert("users", row("id", 7));
        db.insert("users", row("id", 8));
        db.update("users", r -> (int) r.get("id") == 0, row("email", "u0@x"));
        e = assertThrows(IllegalArgumentException.class,
                () -> db.update("users", r -> (int) r.get("id") == 0, row("email", "u1@x")));
        assertEquals("Unique constraint failed for column 'email'", e.getMessage());
        assertEquals(Arrays.asList(1), ids(db.selectEq("users", "email", "u1@x")));
        assertEquals(Arrays.asList(0), ids(db.selectEq("users", "email", "u0@x")));
    }

    @Test
    public void failedInsertLeavesNoTrace() {
        IndexedQueryEngine db = db(2);
        assertThrows(IllegalArgumentException.class, () -> db.insert("users", row("id", 5, "email", "u0@x")));
        assertEquals(2, db.table("users").size());
        assertTrue(db.selectEq("users", "id", 5).isEmpty());
    }

    @Test
    public void selectReturnsCopies() {
        IndexedQueryEngine db = db(1);
        db.selectEq("users", "id", 0).get(0).put("city", "HACK");
        db.select("users", null).get(0).put("city", "HACK");
        assertEquals("B", db.selectEq("users", "id", 0).get(0).get("city"));
    }

    @Test
    public void indexJoinMatchesNestedLoopAndProbes() {
        IndexedQueryEngine db = new IndexedQueryEngine();
        db.createTable(new IndexedQueryEngine.Table("o", Arrays.asList(
                new IndexedQueryEngine.Column("id", Integer.class, true, true),
                new IndexedQueryEngine.Column("uid", Integer.class, false, false))));
        db.createTable(new IndexedQueryEngine.Table("u", Arrays.asList(
                new IndexedQueryEngine.Column("id", Integer.class, true, true),
                new IndexedQueryEngine.Column("n", String.class, false, false))));
        for (int i = 0; i < 3; i++) {
            db.insert("u", row("id", i, "n", "n" + i));
        }
        int[] uids = {2, 0, 2, 9};
        for (int i = 0; i < uids.length; i++) {
            db.insert("o", row("id", i, "uid", uids[i]));
        }
        List<Map<String, Object>> out = db.indexJoin("o", "u", "uid", "id");
        assertEquals(3, out.size());
        assertEquals("n2", out.get(0).get("u.n"));
        assertEquals("n0", out.get(1).get("u.n"));
        assertEquals(2, out.get(2).get("o.id"));
        assertEquals(new HashSet<>(Arrays.asList("o.id", "o.uid", "u.id", "u.n")), out.get(0).keySet());
        assertEquals(3, db.table("u").getRowsScanned());
    }

    @Test
    public void fuzzIndexEqualsScan() {
        Random rng = new Random(7);
        IndexedQueryEngine db = db(0);
        db.createIndex("users", "city");
        db.createIndex("users", "age");
        String[] cities = {"A", "B", "C"};
        int nxt = 0;
        for (int step = 0; step < 300; step++) {
            int op = rng.nextInt(4);
            final int k = rng.nextInt(nxt + 1);
            try {
                if (op < 2) {
                    db.insert("users", row("id", nxt, "email", "e" + rng.nextInt(41),
                            "city", cities[rng.nextInt(3)], "age", 18 + rng.nextInt(5)));
                    nxt++;
                } else if (op == 2) {
                    db.update("users", r -> (int) r.get("id") == k,
                            row("city", cities[rng.nextInt(3)], "age", 18 + rng.nextInt(5)));
                } else {
                    db.delete("users", r -> (int) r.get("id") % 7 == k % 7 && (int) r.get("id") <= k);
                }
            } catch (IllegalArgumentException ignored) {
                if (op < 2) {
                    nxt++;
                }
            }
            for (String c : cities) {
                assertEquals(db.select("users", r -> c.equals(r.get("city"))), db.selectEq("users", "city", c));
            }
            for (int a = 18; a < 23; a++) {
                final int age = a;
                assertEquals(db.select("users", r -> Objects.equals(r.get("age"), age)),
                        db.selectEq("users", "age", age));
            }
        }
    }

    @Test
    public void indexJoinBuildsMissingIndexOnRightColumn() {
        IndexedQueryEngine db = db(4);
        db.createTable(new IndexedQueryEngine.Table("t", Arrays.asList(
                new IndexedQueryEngine.Column("k", Integer.class, true, true),
                new IndexedQueryEngine.Column("city", String.class, false, false))));
        db.insert("t", row("k", 1, "city", "A"));
        db.insert("t", row("k", 2, "city", "B"));
        assertFalse(db.table("users").hasIndex("city"));
        db.table("users").resetRowsScanned();
        List<Map<String, Object>> out = db.indexJoin("t", "users", "city", "city");
        assertTrue(db.table("users").hasIndex("city"));
        assertEquals(4, out.size());
        assertEquals(1, out.get(0).get("users.id"));
        assertEquals(3, out.get(1).get("users.id"));
        assertEquals(0, out.get(2).get("users.id"));
        assertEquals(2, out.get(3).get("users.id"));
        assertEquals(4, db.table("users").getRowsScanned());
    }

    @Test
    public void updateCannotNullAPrimaryKey() {
        IndexedQueryEngine db = db(2);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> db.update("users", r -> Objects.equals(r.get("id"), 1), row("id", null)));
        assertEquals("Primary key 'id' cannot be null", e.getMessage());
        assertEquals(1, db.selectEq("users", "email", "u1@x").get(0).get("id"));
    }

    @Test
    public void nullInOneUniqueColumnDoesNotSkipTheNextOne() {
        IndexedQueryEngine db = new IndexedQueryEngine();
        db.createTable(new IndexedQueryEngine.Table("t", Arrays.asList(
                new IndexedQueryEngine.Column("id", Integer.class, true, true),
                new IndexedQueryEngine.Column("a", String.class, false, true),
                new IndexedQueryEngine.Column("b", String.class, false, true))));
        db.insert("t", row("id", 1, "a", "x", "b", "y"));
        Exception e = assertThrows(IllegalArgumentException.class,
                () -> db.insert("t", row("id", 2, "a", null, "b", "y")));
        assertEquals("Unique constraint failed for column 'b'", e.getMessage());
        assertEquals(1, db.select("t", null).size());
    }

    @Test
    public void primaryKeyAloneGetsAnIndex() {
        IndexedQueryEngine db = new IndexedQueryEngine();
        db.createTable(new IndexedQueryEngine.Table("t", Arrays.asList(
                new IndexedQueryEngine.Column("id", Integer.class, true, false),
                new IndexedQueryEngine.Column("v", Integer.class, false, false))));
        assertTrue(db.table("t").hasIndex("id"));
        assertFalse(db.table("t").hasIndex("v"));
        db.insert("t", row("id", 1, "v", 1));
        db.insert("t", row("id", 2, "v", 1));
        db.table("t").resetRowsScanned();
        assertEquals(1, db.selectEq("t", "id", 2).size());
        assertEquals(1, db.table("t").getRowsScanned());
        assertThrows(IllegalArgumentException.class, () -> db.insert("t", row("id", 2, "v", 3)));
    }

    @Test
    public void selectiveDeleteKeepsTheOtherRows() {
        IndexedQueryEngine db = db(5);
        db.delete("users", r -> (int) r.get("id") == 1 || (int) r.get("id") == 3);
        assertEquals(Arrays.asList(0, 2, 4), ids(db.select("users", null)));
        assertEquals(Arrays.asList(2), ids(db.selectEq("users", "email", "u2@x")));
        assertTrue(db.selectEq("users", "email", "u1@x").isEmpty());
    }

    @Test
    public void joinDoesNotMatchNullKeysToNullKeysLikeSql() {
        // SQL never matches NULL = NULL, so only the non-null keys (5 = 5) join.
        IndexedQueryEngine db = new IndexedQueryEngine();
        for (String n : new String[] {"a", "b"}) {
            db.createTable(new IndexedQueryEngine.Table(n, Arrays.asList(
                    new IndexedQueryEngine.Column("id", Integer.class, true, true),
                    new IndexedQueryEngine.Column("k", Integer.class, false, false))));
        }
        db.insert("a", row("id", 1, "k", null));
        db.insert("a", row("id", 2, "k", 5));
        db.insert("b", row("id", 10, "k", null));
        db.insert("b", row("id", 11, "k", 5));
        List<Map<String, Object>> out = db.indexJoin("a", "b", "k", "k");
        assertEquals(1, out.size());
        assertEquals(2, out.get(0).get("a.id"));
        assertEquals(11, out.get(0).get("b.id"));
    }

    private static IndexedQueryEngine nullJoinDb() {
        IndexedQueryEngine db = new IndexedQueryEngine();
        db.createTable(new IndexedQueryEngine.Table("o", Arrays.asList(
                new IndexedQueryEngine.Column("id", Integer.class, true, true),
                new IndexedQueryEngine.Column("uid", Integer.class, false, false))));
        db.createTable(new IndexedQueryEngine.Table("u", Arrays.asList(
                new IndexedQueryEngine.Column("id", Integer.class, true, true),
                new IndexedQueryEngine.Column("code", Integer.class, false, false))));
        db.insert("o", row("id", 1, "uid", 10));
        db.insert("o", row("id", 2, "uid", null));
        db.insert("o", row("id", 3, "uid", 99));
        db.insert("u", row("id", 10, "code", 1));
        db.insert("u", row("id", 11, "code", null));
        db.insert("u", row("id", 12, "code", null));
        return db;
    }

    @Test
    public void indexJoinNullKeysMatchNothing() {
        IndexedQueryEngine db = nullJoinDb();
        List<Map<String, Object>> byPk = db.indexJoin("o", "u", "uid", "id");
        assertEquals(1, byPk.size());
        assertEquals(1, byPk.get(0).get("o.id"));
        assertEquals(10, byPk.get(0).get("u.id"));
        assertTrue(db.indexJoin("o", "u", "uid", "code").isEmpty());
    }

    @Test
    public void indexJoinNonNullKeysStillMatchWhenRightSideHasNulls() {
        IndexedQueryEngine db = new IndexedQueryEngine();
        db.createTable(new IndexedQueryEngine.Table("o", Arrays.asList(
                new IndexedQueryEngine.Column("id", Integer.class, true, true),
                new IndexedQueryEngine.Column("uid", Integer.class, false, false))));
        db.createTable(new IndexedQueryEngine.Table("u", Arrays.asList(
                new IndexedQueryEngine.Column("id", Integer.class, true, true),
                new IndexedQueryEngine.Column("code", Integer.class, false, false))));
        db.insert("o", row("id", 1, "uid", 7));
        db.insert("u", row("id", 10, "code", 7));
        db.insert("u", row("id", 11, "code", null));
        List<Map<String, Object>> out = db.indexJoin("o", "u", "uid", "code");
        assertEquals(1, out.size());
        assertEquals(10, out.get(0).get("u.id"));
    }
}

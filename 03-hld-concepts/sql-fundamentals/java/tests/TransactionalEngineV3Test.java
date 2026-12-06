import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

public class TransactionalEngineV3Test {

    private static Map<String, Object> row(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    private static TransactionalEngine db(int n) {
        TransactionalEngine db = new TransactionalEngine();
        db.createTable(new TransactionalEngine.Table("acct", Arrays.asList(
                new TransactionalEngine.Column("id", Integer.class, true, true),
                new TransactionalEngine.Column("owner", String.class, false, true),
                new TransactionalEngine.Column("bal", Integer.class, false, false))));
        for (int i = 0; i < n; i++) {
            db.insert("acct", row("id", i, "owner", "o" + i, "bal", 100));
        }
        return db;
    }

    private static List<Object> col(TransactionalEngine db, String c) {
        List<Object> out = new ArrayList<>();
        for (Map<String, Object> r : db.select("acct", null)) {
            out.add(r.get(c));
        }
        return out;
    }

    private static int id(Map<String, Object> r) {
        return (int) r.get("id");
    }

    @Test
    public void commitKeepsChanges() {
        TransactionalEngine db = db(4);
        db.begin();
        assertTrue(db.inTransaction());
        db.update("acct", r -> id(r) == 0, row("bal", 50));
        db.commit();
        assertFalse(db.inTransaction());
        assertEquals(50, db.select("acct", r -> id(r) == 0).get(0).get("bal"));
        Exception e = assertThrows(IllegalStateException.class, db::rollback);
        assertEquals("No active transaction", e.getMessage());
    }

    @Test
    public void rollbackRestoresRowsAndOrder() {
        TransactionalEngine db = db(4);
        List<Map<String, Object>> before = db.select("acct", null);
        db.begin();
        db.delete("acct", r -> id(r) == 1 || id(r) == 2);
        db.update("acct", r -> true, row("bal", 0));
        db.insert("acct", row("id", 9, "owner", "o9", "bal", 1));
        db.delete("acct", r -> id(r) == 0);
        assertEquals(Arrays.asList(3, 9), col(db, "id"));
        db.rollback();
        assertFalse(db.inTransaction());
        assertEquals(before, db.select("acct", null));
        assertEquals(Arrays.asList(0, 1, 2, 3), col(db, "id"));
    }

    @Test
    public void rollbackFreesUniqueValues() {
        TransactionalEngine db = db(1);
        db.begin();
        db.insert("acct", row("id", 5, "owner", "new", "bal", 1));
        db.rollback();
        db.insert("acct", row("id", 5, "owner", "new", "bal", 2));
        assertEquals(2, db.select("acct", r -> id(r) == 5).get(0).get("bal"));
    }

    @Test
    public void beginTwiceAndCommitWithoutBeginFail() {
        TransactionalEngine db = db(1);
        Exception e = assertThrows(IllegalStateException.class, db::commit);
        assertEquals("No active transaction", e.getMessage());
        db.begin();
        e = assertThrows(IllegalStateException.class, db::begin);
        assertEquals("Transaction already active", e.getMessage());
        db.commit();
        db.begin();
        db.rollback();
    }

    @Test
    public void failedStatementIsAtomicOutsideATransaction() {
        TransactionalEngine db = db(4);
        Exception e = assertThrows(IllegalArgumentException.class,
                () -> db.update("acct", r -> true, row("owner", "same")));
        assertEquals("Unique constraint failed for column 'owner'", e.getMessage());
        assertEquals(Arrays.asList("o0", "o1", "o2", "o3"), col(db, "owner"));
    }

    @Test
    public void failedStatementInsideTransactionKeepsEarlierWork() {
        TransactionalEngine db = db(4);
        db.begin();
        db.update("acct", r -> id(r) == 0, row("bal", 7));
        assertThrows(IllegalArgumentException.class, () -> db.update("acct", r -> true, row("owner", "same")));
        assertEquals(Arrays.asList("o0", "o1", "o2", "o3"), col(db, "owner"));
        assertEquals(7, col(db, "bal").get(0));
        db.commit();
        assertEquals(7, col(db, "bal").get(0));
    }

    @Test
    public void validationMessages() {
        TransactionalEngine db = db(1);
        Exception e = assertThrows(IllegalArgumentException.class, () -> db.insert("acct", row("owner", "x")));
        assertEquals("Primary key 'id' cannot be null", e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> db.insert("acct", row("id", "1")));
        assertEquals("Column 'id' expects Integer, got String", e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> db.insert("acct", row("id", 0, "owner", "z")));
        assertEquals("Unique constraint failed for column 'id'", e.getMessage());
        assertEquals(1, db.select("acct", null).size());
    }

    @Test
    public void savepoints() {
        TransactionalEngine db = db(4);
        db.begin();
        db.update("acct", r -> id(r) == 0, row("bal", 1));
        db.savepoint("a");
        db.update("acct", r -> id(r) == 0, row("bal", 2));
        db.savepoint("b");
        db.delete("acct", r -> id(r) == 3);
        db.rollbackTo("a");
        assertEquals(1, col(db, "bal").get(0));
        assertEquals(4, db.select("acct", null).size());
        Exception e = assertThrows(NoSuchElementException.class, () -> db.rollbackTo("b"));
        assertEquals("Unknown savepoint 'b'", e.getMessage());
        db.update("acct", r -> id(r) == 0, row("bal", 3));
        db.rollbackTo("a");
        assertEquals(1, col(db, "bal").get(0));
        db.commit();
        assertEquals(1, col(db, "bal").get(0));
    }

    @Test
    public void savepointNeedsTransaction() {
        TransactionalEngine db = db(1);
        Exception e = assertThrows(IllegalStateException.class, () -> db.savepoint("a"));
        assertEquals("No active transaction", e.getMessage());
        e = assertThrows(IllegalStateException.class, () -> db.rollbackTo("a"));
        assertEquals("No active transaction", e.getMessage());
    }

    @Test
    public void newTransactionDoesNotSeeOldSavepoints() {
        TransactionalEngine db = db(1);
        db.begin();
        db.savepoint("a");
        db.commit();
        db.begin();
        assertThrows(NoSuchElementException.class, () -> db.rollbackTo("a"));
    }

    @Test
    public void sameNamedSavepointRollsBackToLatest() {
        TransactionalEngine db = db(4);
        db.begin();
        db.savepoint("s");
        db.update("acct", r -> id(r) == 0, row("bal", 1));
        db.savepoint("s");
        db.update("acct", r -> id(r) == 0, row("bal", 2));
        db.rollbackTo("s");
        assertEquals(1, col(db, "bal").get(0));
    }

    @Test
    public void selectReturnsCopiesAndDuplicateRowsRollBackByIdentity() {
        TransactionalEngine db = new TransactionalEngine();
        db.createTable(new TransactionalEngine.Table("t", Arrays.asList(
                new TransactionalEngine.Column("v", Integer.class, false, false))));
        db.insert("t", row("v", 1));
        db.begin();
        db.insert("t", row("v", 1));
        db.select("t", null).get(0).put("v", 99);
        db.rollback();
        List<Map<String, Object>> rows = db.select("t", null);
        assertEquals(1, rows.size());
        assertEquals(1, rows.get(0).get("v"));
    }

    @Test
    public void fuzzRollbackRestoresSnapshot() {
        Random rng = new Random(11);
        TransactionalEngine db = db(6);
        for (int round = 0; round < 60; round++) {
            List<Map<String, Object>> snap = db.select("acct", null);
            db.begin();
            int steps = 1 + rng.nextInt(6);
            for (int s = 0; s < steps; s++) {
                final int k = rng.nextInt(13);
                int op = rng.nextInt(4);
                try {
                    if (op == 0) {
                        db.insert("acct", row("id", k, "owner", "o" + rng.nextInt(13), "bal", rng.nextInt(10)));
                    } else if (op == 1) {
                        db.update("acct", r -> id(r) <= k, row("bal", rng.nextInt(10), "owner", "o" + rng.nextInt(13)));
                    } else if (op == 2) {
                        db.delete("acct", r -> id(r) % 5 == k % 5);
                    } else {
                        db.savepoint("p");
                    }
                } catch (IllegalArgumentException ignored) {
                    // a failed statement leaves no trace
                }
            }
            db.rollback();
            assertEquals(snap, db.select("acct", null));
        }
    }

    @Test
    public void nullUniqueValuesDoNotCollide() {
        TransactionalEngine db = db(0);
        db.insert("acct", row("id", 1, "owner", null));
        db.insert("acct", row("id", 2, "owner", null));
        db.update("acct", r -> true, row("owner", null));
        assertEquals(Arrays.asList(null, null), col(db, "owner"));
    }

    @Test
    public void updateCannotNullAPrimaryKey() {
        TransactionalEngine db = db(2);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> db.update("acct", r -> Objects.equals(r.get("id"), 1), row("id", null)));
        assertEquals("Primary key 'id' cannot be null", e.getMessage());
        assertEquals(1, db.select("acct", null).get(1).get("id"));
    }

    @Test
    public void rollbackRemovesKeysAnUpdateAdded() {
        TransactionalEngine db = db(1);
        List<Map<String, Object>> before = db.select("acct", null);
        db.begin();
        db.update("acct", r -> true, row("extra", 1));
        assertEquals(1, db.select("acct", null).get(0).get("extra"));
        db.rollback();
        assertEquals(before, db.select("acct", null));
        assertFalse(db.select("acct", null).get(0).containsKey("extra"));
    }

    @Test
    public void savepointMarksStayAlignedAfterRollbackTo() {
        TransactionalEngine db = db(1);
        db.begin();
        db.update("acct", r -> true, row("bal", 1));
        db.savepoint("a");
        db.update("acct", r -> true, row("bal", 2));
        db.savepoint("b");
        db.rollbackTo("a");
        db.update("acct", r -> true, row("bal", 3));
        db.update("acct", r -> true, row("bal", 4));
        db.savepoint("c");
        db.update("acct", r -> true, row("bal", 5));
        db.rollbackTo("c");
        assertEquals(4, col(db, "bal").get(0));
    }

    @Test
    public void savepointsFromAnEndedTransactionLeaveNoMarksBehind() {
        TransactionalEngine db = db(1);
        db.begin();
        db.update("acct", r -> true, row("bal", 1));
        db.savepoint("x");
        db.commit();
        db.begin();
        db.update("acct", r -> true, row("bal", 2));
        db.update("acct", r -> true, row("bal", 3));
        db.savepoint("a");
        db.update("acct", r -> true, row("bal", 4));
        db.rollbackTo("a");
        assertEquals(3, col(db, "bal").get(0));
    }

    @Test
    public void nullInOneUniqueColumnDoesNotSkipTheNextOne() {
        TransactionalEngine db = new TransactionalEngine();
        db.createTable(new TransactionalEngine.Table("t", Arrays.asList(
                new TransactionalEngine.Column("id", Integer.class, true, true),
                new TransactionalEngine.Column("a", String.class, false, true),
                new TransactionalEngine.Column("b", String.class, false, true))));
        db.insert("t", row("id", 0, "a", "p", "b", "x"));
        db.insert("t", row("id", 1, "a", "q", "b", "y"));
        List<Map<String, Object>> before = db.select("t", null);
        Exception e = assertThrows(IllegalArgumentException.class,
                () -> db.update("t", r -> id(r) == 0, row("a", null, "b", "y")));
        assertEquals("Unique constraint failed for column 'b'", e.getMessage());
        assertEquals(before, db.select("t", null));
    }

    @Test
    public void primaryKeyAloneIsUnique() {
        TransactionalEngine db = new TransactionalEngine();
        db.createTable(new TransactionalEngine.Table("t", Arrays.asList(
                new TransactionalEngine.Column("id", Integer.class, true, false),
                new TransactionalEngine.Column("v", Integer.class, false, false))));
        db.insert("t", row("id", 1, "v", 1));
        Exception e = assertThrows(IllegalArgumentException.class, () -> db.insert("t", row("id", 1, "v", 2)));
        assertEquals("Unique constraint failed for column 'id'", e.getMessage());
        db.insert("t", row("id", 2, "v", 1));
    }

    @Test
    public void anyErrorInAStatementRestoresEarlierRows() {
        TransactionalEngine db = db(4);
        List<Map<String, Object>> before = db.select("acct", null);
        java.util.function.Predicate<Map<String, Object>> boom = r -> {
            if (id(r) == 1) {
                throw new ArithmeticException("boom");
            }
            return true;
        };
        assertThrows(ArithmeticException.class, () -> db.update("acct", boom, row("bal", 0)));
        assertEquals(before, db.select("acct", null));
        db.begin();
        assertThrows(ArithmeticException.class, () -> db.update("acct", boom, row("bal", 0)));
        db.rollback();
        assertEquals(before, db.select("acct", null));
    }

    @Test
    public void rollbackToTheSameSavepointTwiceAndToAnOlderOne() {
        TransactionalEngine db = db(1);
        db.begin();
        db.update("acct", r -> true, row("bal", 1));
        db.savepoint("a");
        db.update("acct", r -> true, row("bal", 2));
        db.savepoint("b");
        db.update("acct", r -> true, row("bal", 3));
        db.rollbackTo("b");
        assertEquals(2, col(db, "bal").get(0));
        db.update("acct", r -> true, row("bal", 4));
        db.rollbackTo("b");
        assertEquals(2, col(db, "bal").get(0));
        db.rollbackTo("a");
        assertEquals(1, col(db, "bal").get(0));
        Exception e = assertThrows(NoSuchElementException.class, () -> db.rollbackTo("b"));
        assertEquals("Unknown savepoint 'b'", e.getMessage());
        db.rollbackTo("a");
        db.rollback();
        assertEquals(100, col(db, "bal").get(0));
    }
}

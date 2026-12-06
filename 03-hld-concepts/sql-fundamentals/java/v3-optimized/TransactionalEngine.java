import java.util.*;
import java.util.function.Predicate;

/**
 * Relational engine with single-connection transactions: begin, commit, rollback and named
 * savepoints. Every write produces undo actions. A failed statement is undone on the spot,
 * and a transaction keeps its statements' undo actions so rollback can replay them in reverse.
 */
public class TransactionalEngine {

    public static class Column {
        public final String name;
        public final Class<?> type;
        public final boolean primaryKey;
        public final boolean unique;

        public Column(String name, Class<?> type, boolean primaryKey, boolean unique) {
            this.name = name;
            this.type = type;
            this.primaryKey = primaryKey;
            this.unique = unique;
        }
    }

    public static class Table {
        public final String name;
        public final Map<String, Column> columns = new LinkedHashMap<>();
        private final List<Map<String, Object>> rows = new ArrayList<>();
        private final List<String> primaryKeys = new ArrayList<>();
        private final List<String> uniqueColumns = new ArrayList<>();

        public Table(String name, List<Column> cols) {
            this.name = name;
            for (Column c : cols) {
                columns.put(c.name, c);
                if (c.primaryKey) {
                    primaryKeys.add(c.name);
                }
                if (c.unique || c.primaryKey) {
                    uniqueColumns.add(c.name);
                }
            }
        }

        private void validate(Map<String, Object> row, boolean isUpdate, Map<String, Object> original) {
            for (Map.Entry<String, Object> e : row.entrySet()) {
                Column c = columns.get(e.getKey());
                if (c != null && e.getValue() != null && !c.type.isInstance(e.getValue())) {
                    throw new IllegalArgumentException("Column '" + c.name + "' expects " + c.type.getSimpleName()
                            + ", got " + e.getValue().getClass().getSimpleName());
                }
            }
            // Primary keys can never be null, on insert or when an update sets one to null
            for (String pk : primaryKeys) {
                if (row.get(pk) == null) {
                    throw new IllegalArgumentException("Primary key '" + pk + "' cannot be null");
                }
            }
            for (String col : uniqueColumns) {
                Object v = row.get(col);
                if (v == null) {
                    continue;
                }
                for (Map<String, Object> other : rows) {
                    if (other != original && Objects.equals(other.get(col), v)) {
                        throw new IllegalArgumentException("Unique constraint failed for column '" + col + "'");
                    }
                }
            }
        }

        void insert(Map<String, Object> row, List<Runnable> undo) {
            Map<String, Object> full = new HashMap<>();
            for (String col : columns.keySet()) {
                full.put(col, row.get(col));
            }
            validate(full, false, null);
            rows.add(full);
            undo.add(() -> rows.removeIf(r -> r == full));
        }

        void update(Predicate<Map<String, Object>> predicate, Map<String, Object> updates, List<Runnable> undo) {
            for (Map<String, Object> row : rows) {
                if (predicate.test(row)) {
                    Map<String, Object> merged = new HashMap<>(row);
                    merged.putAll(updates);
                    validate(merged, true, row);
                    Map<String, Object> before = new HashMap<>(row);
                    row.putAll(updates);
                    undo.add(() -> {
                        row.clear();
                        row.putAll(before);
                    });
                }
            }
        }

        void delete(Predicate<Map<String, Object>> predicate, List<Runnable> undo) {
            List<Integer> indexes = new ArrayList<>();
            List<Map<String, Object>> removed = new ArrayList<>();
            for (int i = 0; i < rows.size(); i++) {
                if (predicate.test(rows.get(i))) {
                    indexes.add(i);
                    removed.add(rows.get(i));
                }
            }
            rows.removeIf(r -> removed.stream().anyMatch(x -> x == r));
            undo.add(() -> {
                for (int k = 0; k < removed.size(); k++) { // ascending: each insert lands at its old index
                    rows.add(indexes.get(k), removed.get(k));
                }
            });
        }

        List<Map<String, Object>> select(Predicate<Map<String, Object>> predicate) {
            List<Map<String, Object>> out = new ArrayList<>();
            for (Map<String, Object> r : rows) {
                if (predicate == null || predicate.test(r)) {
                    out.add(new HashMap<>(r));
                }
            }
            return out;
        }
    }

    private final Map<String, Table> tables = new HashMap<>();
    private List<Runnable> log = null;
    private final List<String> savepointNames = new ArrayList<>();
    private final List<Integer> savepointMarks = new ArrayList<>();

    public boolean inTransaction() {
        return log != null;
    }

    public void createTable(Table table) {
        tables.put(table.name, table);
    }

    public void begin() {
        if (log != null) {
            throw new IllegalStateException("Transaction already active");
        }
        log = new ArrayList<>();
    }

    public void commit() {
        requireTx();
        endTx();
    }

    public void rollback() {
        requireTx();
        unwind(0);
        endTx();
    }

    public void savepoint(String name) {
        requireTx();
        savepointNames.add(name);
        savepointMarks.add(log.size());
    }

    public void rollbackTo(String name) {
        requireTx();
        for (int i = savepointNames.size() - 1; i >= 0; i--) {
            if (savepointNames.get(i).equals(name)) {
                unwind(savepointMarks.get(i));
                while (savepointNames.size() > i + 1) { // the savepoint itself stays usable
                    savepointNames.remove(savepointNames.size() - 1);
                    savepointMarks.remove(savepointMarks.size() - 1);
                }
                return;
            }
        }
        throw new NoSuchElementException("Unknown savepoint '" + name + "'");
    }

    private void requireTx() {
        if (log == null) {
            throw new IllegalStateException("No active transaction");
        }
    }

    private void endTx() {
        log = null;
        savepointNames.clear();
        savepointMarks.clear();
    }

    private void unwind(int keep) {
        while (log.size() > keep) {
            log.remove(log.size() - 1).run();
        }
    }

    private interface Statement {
        void run(List<Runnable> undo);
    }

    private void execute(Statement statement) {
        List<Runnable> undo = new ArrayList<>();
        try {
            statement.run(undo);
        } catch (RuntimeException e) {
            for (int i = undo.size() - 1; i >= 0; i--) { // a failed statement leaves no partial effect
                undo.get(i).run();
            }
            throw e;
        }
        if (log != null) {
            log.addAll(undo);
        }
    }

    public void insert(String table, Map<String, Object> row) {
        execute(undo -> tables.get(table).insert(row, undo));
    }

    public void update(String table, Predicate<Map<String, Object>> predicate, Map<String, Object> updates) {
        execute(undo -> tables.get(table).update(predicate, updates, undo));
    }

    public void delete(String table, Predicate<Map<String, Object>> predicate) {
        execute(undo -> tables.get(table).delete(predicate, undo));
    }

    public List<Map<String, Object>> select(String table, Predicate<Map<String, Object>> predicate) {
        return tables.get(table).select(predicate);
    }
}

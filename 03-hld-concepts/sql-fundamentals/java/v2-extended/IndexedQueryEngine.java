import java.util.*;
import java.util.function.Predicate;

/**
 * Relational engine with secondary indexes. Rows live under increasing row ids; an index maps
 * a column value to the sorted set of row ids holding it, so lookups return scan order.
 * Unique and primary key columns are indexed automatically.
 */
public class IndexedQueryEngine {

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
        private final TreeMap<Integer, Map<String, Object>> rows = new TreeMap<>();
        private final Map<String, Map<Object, TreeSet<Integer>>> indexes = new HashMap<>();
        private final List<String> primaryKeys = new ArrayList<>();
        private final List<String> uniqueColumns = new ArrayList<>();
        private int nextId = 0;
        private long rowsScanned = 0;

        public Table(String name, List<Column> cols) {
            this.name = name;
            for (Column c : cols) {
                columns.put(c.name, c);
                if (c.primaryKey) {
                    primaryKeys.add(c.name);
                }
                if (c.unique || c.primaryKey) {
                    uniqueColumns.add(c.name);
                    indexes.put(c.name, new HashMap<>());
                }
            }
        }

        public long getRowsScanned() {
            return rowsScanned;
        }

        public void resetRowsScanned() {
            rowsScanned = 0;
        }

        public int size() {
            return rows.size();
        }

        public boolean hasIndex(String col) {
            return indexes.containsKey(col);
        }

        /** Number of distinct values currently held by the index on col (0 when there is none). */
        public int indexKeyCount(String col) {
            Map<Object, TreeSet<Integer>> index = indexes.get(col);
            return index == null ? 0 : index.size();
        }

        public void createIndex(String col) {
            if (!columns.containsKey(col)) {
                throw new IllegalArgumentException("Unknown column '" + col + "'");
            }
            if (indexes.containsKey(col)) {
                return;
            }
            Map<Object, TreeSet<Integer>> index = new HashMap<>();
            for (Map.Entry<Integer, Map<String, Object>> e : rows.entrySet()) {
                index.computeIfAbsent(e.getValue().get(col), k -> new TreeSet<>()).add(e.getKey());
            }
            indexes.put(col, index);
        }

        public void dropIndex(String col) {
            if (uniqueColumns.contains(col)) {
                throw new IllegalArgumentException("Cannot drop index on unique column '" + col + "'");
            }
            indexes.remove(col);
        }

        private void indexAdd(int rid, Map<String, Object> row) {
            for (Map.Entry<String, Map<Object, TreeSet<Integer>>> e : indexes.entrySet()) {
                e.getValue().computeIfAbsent(row.get(e.getKey()), k -> new TreeSet<>()).add(rid);
            }
        }

        private void indexRemove(int rid, Map<String, Object> row) {
            for (Map.Entry<String, Map<Object, TreeSet<Integer>>> e : indexes.entrySet()) {
                Object v = row.get(e.getKey());
                TreeSet<Integer> bucket = e.getValue().get(v);
                bucket.remove(rid);
                if (bucket.isEmpty()) {
                    e.getValue().remove(v);
                }
            }
        }

        private void validate(Map<String, Object> row, boolean isUpdate, Integer ownId) {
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
                TreeSet<Integer> owners = indexes.get(col).get(v);
                if (owners != null) {
                    for (int owner : owners) {
                        if (ownId == null || owner != ownId) {
                            throw new IllegalArgumentException("Unique constraint failed for column '" + col + "'");
                        }
                    }
                }
            }
        }

        public void insert(Map<String, Object> row) {
            Map<String, Object> full = new HashMap<>();
            for (String col : columns.keySet()) {
                full.put(col, row.get(col));
            }
            validate(full, false, null);
            int rid = nextId++;
            rows.put(rid, full);
            indexAdd(rid, full);
        }

        public void update(Predicate<Map<String, Object>> predicate, Map<String, Object> updates) {
            for (Integer rid : new ArrayList<>(rows.keySet())) {
                Map<String, Object> row = rows.get(rid);
                if (predicate.test(row)) {
                    Map<String, Object> merged = new HashMap<>(row);
                    merged.putAll(updates);
                    validate(merged, true, rid);
                    indexRemove(rid, row);
                    row.putAll(updates);
                    indexAdd(rid, row);
                }
            }
        }

        public void delete(Predicate<Map<String, Object>> predicate) {
            List<Integer> doomed = new ArrayList<>();
            for (Map.Entry<Integer, Map<String, Object>> e : rows.entrySet()) {
                if (predicate.test(e.getValue())) {
                    doomed.add(e.getKey());
                }
            }
            for (int rid : doomed) {
                indexRemove(rid, rows.get(rid));
                rows.remove(rid);
            }
        }

        public List<Map<String, Object>> select(Predicate<Map<String, Object>> predicate) {
            rowsScanned += rows.size();
            List<Map<String, Object>> out = new ArrayList<>();
            for (Map<String, Object> r : rows.values()) {
                if (predicate == null || predicate.test(r)) {
                    out.add(new HashMap<>(r));
                }
            }
            return out;
        }

        public List<Map<String, Object>> selectEq(String col, Object value) {
            if (!columns.containsKey(col)) {
                throw new IllegalArgumentException("Unknown column '" + col + "'");
            }
            if (!indexes.containsKey(col)) {
                return select(r -> Objects.equals(r.get(col), value));
            }
            TreeSet<Integer> rids = indexes.get(col).get(value);
            List<Map<String, Object>> out = new ArrayList<>();
            if (rids != null) {
                for (int rid : rids) {
                    rowsScanned++;
                    out.add(new HashMap<>(rows.get(rid)));
                }
            }
            return out;
        }
    }

    private final Map<String, Table> tables = new HashMap<>();

    public void createTable(Table table) {
        tables.put(table.name, table);
    }

    public Table table(String name) {
        return tables.get(name);
    }

    public void createIndex(String table, String col) {
        tables.get(table).createIndex(col);
    }

    public void insert(String table, Map<String, Object> row) {
        tables.get(table).insert(row);
    }

    public void update(String table, Predicate<Map<String, Object>> predicate, Map<String, Object> updates) {
        tables.get(table).update(predicate, updates);
    }

    public void delete(String table, Predicate<Map<String, Object>> predicate) {
        tables.get(table).delete(predicate);
    }

    public List<Map<String, Object>> select(String table, Predicate<Map<String, Object>> predicate) {
        return tables.get(table).select(predicate);
    }

    public List<Map<String, Object>> selectEq(String table, String col, Object value) {
        return tables.get(table).selectEq(col, value);
    }

    /** Equi-join: scan the left table, probe an index on the right column (built if missing). */
    public List<Map<String, Object>> indexJoin(String left, String right, String leftCol, String rightCol) {
        Table t2 = tables.get(right);
        t2.createIndex(rightCol);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r1 : tables.get(left).select(null)) {
            if (r1.get(leftCol) == null) {
                continue; // SQL: NULL never equals NULL, so a null key matches nothing
            }
            for (Map<String, Object> r2 : t2.selectEq(rightCol, r1.get(leftCol))) {
                Map<String, Object> merged = new HashMap<>();
                r1.forEach((k, v) -> merged.put(left + "." + k, v));
                r2.forEach((k, v) -> merged.put(right + "." + k, v));
                out.add(merged);
            }
        }
        return out;
    }
}

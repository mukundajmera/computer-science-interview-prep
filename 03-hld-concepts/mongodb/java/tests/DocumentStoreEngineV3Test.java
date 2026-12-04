import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import v3optimized.DocumentStoreEngine;
import v3optimized.DocumentStoreEngine.Document;

public class DocumentStoreEngineV3Test {
    // --- helpers ---
    private DocumentStoreEngine engine;
    private DocumentStoreEngine.Collection users;

    private static Document doc(Object... keyValues) {
        Document d = new Document();
        for (int i = 0; i < keyValues.length; i += 2) {
            d.put((String) keyValues[i], keyValues[i + 1]);
        }
        return d;
    }

    private static String ids(List<Document> docs) {
        List<String> out = new ArrayList<>();
        for (Document d : docs) {
            out.add((String) d.get("_id"));
        }
        Collections.sort(out);
        return String.join(",", out);
    }

    private String find(Document query) {
        return ids(engine.find("u", query));
    }

    private static Set<String> set(String... values) {
        return new HashSet<>(Arrays.asList(values));
    }

    @SuppressWarnings("unchecked")
    private Map<Object, Set<String>> index(String field) throws Exception {
        Field f = DocumentStoreEngine.Collection.class.getDeclaredField("indexes");
        f.setAccessible(true);
        return ((Map<String, Map<Object, Set<String>>>) f.get(users)).get(field);
    }

    private static class SpyLock implements ReadWriteLock {
        int reads;
        int readUnlocks;
        int writes;
        int writeUnlocks;
        private final Lock read = new CountingLock(true);
        private final Lock write = new CountingLock(false);

        private class CountingLock implements Lock {
            private final boolean isRead;

            CountingLock(boolean isRead) {
                this.isRead = isRead;
            }

            public void lock() {
                if (isRead) reads++; else writes++;
            }

            public void unlock() {
                if (isRead) readUnlocks++; else writeUnlocks++;
            }

            public void lockInterruptibly() {
            }

            public boolean tryLock() {
                return true;
            }

            public boolean tryLock(long time, TimeUnit unit) {
                return true;
            }

            public Condition newCondition() {
                return null;
            }
        }

        public Lock readLock() {
            return read;
        }

        public Lock writeLock() {
            return write;
        }
    }

    private SpyLock spyOnUsers() throws Exception {
        SpyLock spy = new SpyLock();
        Field f = DocumentStoreEngine.Collection.class.getDeclaredField("lock");
        f.setAccessible(true);
        f.set(users, spy);
        return spy;
    }

    @BeforeEach
    public void setUp() {
        engine = new DocumentStoreEngine();
        engine.insert("u", doc("name", "Alice", "age", 25, "address", doc("city", "NYC", "zip", "1"),
            "tags", Arrays.asList("a", "b")));
        engine.insert("u", doc("name", "Bob", "age", 30, "address", doc("city", "SF", "zip", "2"),
            "tags", new ArrayList<>()));
        engine.insert("u", doc("name", "Cara", "age", 35, "address", doc("city", "NYC", "zip", "3")));
        users = engine.getCollection("u");
    }

    @Test
    public void documentsBuildUpWithAppendAndCopyFromAMap() {
        Document d = new Document().append("a", 1).append("b", "two");
        assertEquals(2, d.size());
        assertEquals(1, d.get("a"));
        assertEquals("two", d.get("b"));
        Document copy = new Document(d);
        assertEquals(d, copy);
        assertNotSame(d, copy);
        assertSame(d, d.append("c", 3));
        assertEquals(0, new Document().size());
    }

    // --- insert ---
    @Test
    public void generatedIdsCountUpAndExplicitIdsAreStringified() {
        DocumentStoreEngine e = new DocumentStoreEngine();
        assertEquals("1", e.insert("c", doc("x", 1)));
        assertEquals("2", e.insert("c", doc("x", 2)));
        assertEquals("7", e.insert("c", doc("_id", 7, "x", 3)));
        assertEquals("3", e.insert("c", doc("x", 4)));
        List<Document> found = e.find("c", doc("_id", "7"));
        assertEquals(1, found.size());
        assertEquals(3, found.get(0).get("x"));
    }

    @Test
    public void insertWritesTheIdIntoTheInputDocument() {
        Document d = doc("name", "Dan");
        String id = engine.insert("u", d);
        assertEquals(id, d.get("_id"));
    }

    @Test
    public void insertingTheSameIdReplacesTheDocument() {
        engine.insert("u", doc("_id", "1", "name", "New"));
        List<Document> found = engine.find("u", doc("_id", "1"));
        assertEquals(1, found.size());
        assertEquals("New", found.get(0).get("name"));
        assertEquals(null, found.get(0).get("age"));
        assertEquals("1,2,3", find(null));
    }

    @Test
    public void storedDocumentsAreCopiedAtTheTopLevel() {
        Document d = doc("name", "Dan");
        String id = engine.insert("u", d);
        d.put("name", "Changed");
        assertEquals("Dan", engine.find("u", doc("_id", id)).get(0).get("name"));
        Document found = engine.find("u", doc("_id", id)).get(0);
        found.put("name", "Changed again");
        assertEquals("Dan", engine.find("u", doc("_id", id)).get(0).get("name"));
    }

    // --- find and operators ---
    @Test
    public void findWithoutAQueryReturnsEverything() {
        assertEquals("1,2,3", find(null));
        assertEquals("1,2,3", find(new Document()));
        assertEquals("1,2,3", ids(users.find(null, null)));
        assertEquals("1,2,3", ids(engine.find("u", null, new Document())));
    }

    @Test
    public void plainEqualityAndNestedPaths() {
        assertEquals("2", find(doc("name", "Bob")));
        assertEquals("1,3", find(doc("address.city", "NYC")));
        assertEquals("", find(doc("address.city", "LA")));
        assertEquals("", find(doc("name.first", "Bob")));
        assertEquals("1", find(doc("name", "Alice", "age", 25)));
        assertEquals("", find(doc("name", "Alice", "age", 30)));
    }

    @Test
    public void eqOperator() {
        assertEquals("2", find(doc("age", doc("$eq", 30))));
        assertEquals("", find(doc("age", doc("$eq", 31))));
    }

    @Test
    public void gtOperatorIsStrictAndSkipsMissingValues() {
        assertEquals("2,3", find(doc("age", doc("$gt", 25))));
        assertEquals("", find(doc("age", doc("$gt", 35))));
        assertEquals("", find(doc("missing", doc("$gt", 0))));
        assertEquals("1,2,3", find(doc("name", doc("$gt", "A"))));
        assertEquals("", find(doc("age", doc("$gt", new Object()))));
    }

    @Test
    public void inOperator() {
        assertEquals("1,3", find(doc("age", doc("$in", Arrays.asList(25, 35, 99)))));
        assertEquals("2", find(doc("age", doc("$in", new HashSet<>(Arrays.asList(30))))));
        assertEquals("", find(doc("age", doc("$in", 25))));
        assertEquals("", find(doc("age", doc("$in", new ArrayList<>()))));
    }

    @Test
    public void elemMatchOperator() {
        DocumentStoreEngine e = new DocumentStoreEngine();
        e.insert("c", doc("items", Arrays.asList(doc("n", "a", "q", 1), doc("n", "b", "q", 5))));
        e.insert("c", doc("items", Arrays.asList(doc("n", "a", "q", 5))));
        e.insert("c", doc("items", Arrays.asList("a", 5)));
        e.insert("c", doc("items", "text"));
        assertEquals("1", ids(e.find("c", doc("items", doc("$elemMatch", doc("n", "b", "q", doc("$gt", 1)))))));
        assertEquals("1,2", ids(e.find("c", doc("items", doc("$elemMatch", doc("q", 5))))));
        assertEquals("", ids(e.find("c", doc("items", doc("$elemMatch", doc("n", "z"))))));
        assertEquals("", ids(e.find("c", doc("missing", doc("$elemMatch", doc("n", "a"))))));
    }

    @Test
    public void unknownOperatorsAndCombinedOperators() {
        assertEquals("", find(doc("age", doc("$lt", 99))));
        assertEquals("2", find(doc("age", doc("$gt", 25, "$in", Arrays.asList(30, 99)))));
        assertEquals("", find(doc("age", doc("$gt", 25, "$lt", 99))));
        assertEquals("", find(doc("age", doc("$gt", 99, "$in", Arrays.asList(30)))));
        assertEquals("", find(doc("age", doc("$eq", 30), "name", "Alice")));
    }

    // --- projection ---
    @Test
    public void includeProjection() {
        List<Document> found = engine.find("u", doc("name", "Alice"), doc("name", 1, "address.city", 1));
        assertEquals(1, found.size());
        Document d = found.get(0);
        assertEquals(3, d.size());
        assertEquals("1", d.get("_id"));
        assertEquals("Alice", d.get("name"));
        assertEquals(doc("city", "NYC"), d.get("address"));
    }

    @Test
    public void includeProjectionCanDropTheIdAndSkipsMissingFields() {
        Document d = engine.find("u", doc("name", "Cara"), doc("name", 1, "tags", 1, "_id", 0)).get(0);
        assertEquals(doc("name", "Cara"), d);
        d = engine.find("u", doc("name", "Cara"), doc("name", 1, "_id", 1)).get(0);
        assertEquals(doc("_id", "3", "name", "Cara"), d);
    }

    @Test
    public void includeProjectionKeepsZeroAndEmptyValues() {
        DocumentStoreEngine e = new DocumentStoreEngine();
        e.insert("c", doc("n", 0, "l", new ArrayList<>(), "s", ""));
        assertEquals(doc("_id", "1", "n", 0, "l", new ArrayList<>(), "s", ""),
            e.find("c", null, doc("n", 1, "l", 1, "s", 1)).get(0));
    }

    @Test
    public void excludeProjection() {
        Document d = engine.find("u", doc("name", "Alice"), doc("age", 0, "address.zip", 0, "tags", 0)).get(0);
        assertEquals(3, d.size());
        assertEquals("1", d.get("_id"));
        assertEquals("Alice", d.get("name"));
        assertEquals(doc("city", "NYC"), d.get("address"));
        d = engine.find("u", doc("name", "Alice"), doc("_id", 0)).get(0);
        assertEquals(false, d.containsKey("_id"));
        assertEquals(4, d.size());
    }

    @Test
    public void excludeProjectionIgnoresPathsThatDoNotExist() {
        Document d = engine.find("u", doc("name", "Alice"),
            doc("nope", 0, "name.x", 0, "nope.deeper", 0, "nope.age", 0, "name.age", 0)).get(0);
        assertEquals(5, d.size());
        assertEquals("Alice", d.get("name"));
        assertEquals(25, d.get("age"));
    }

    @Test
    public void emptyProjectionReturnsTheWholeDocument() {
        assertEquals(engine.find("u", doc("name", "Bob")), engine.find("u", doc("name", "Bob"), new Document()));
        assertEquals(5, engine.find("u", doc("name", "Alice"), new Document()).get(0).size());
        assertEquals(5, engine.find("u", doc("name", "Alice"), null).get(0).size());
    }

    // --- indexes ---
    @Test
    public void createIndexCoversExistingDocuments() throws Exception {
        engine.createIndex("u", "age");
        engine.createIndex("u", "address.city");
        engine.createIndex("u", "nothing");
        Map<Object, Set<String>> ageIndex = new HashMap<>();
        ageIndex.put(25, set("1"));
        ageIndex.put(30, set("2"));
        ageIndex.put(35, set("3"));
        assertEquals(ageIndex, index("age"));
        Map<Object, Set<String>> cityIndex = new HashMap<>();
        cityIndex.put("NYC", set("1", "3"));
        cityIndex.put("SF", set("2"));
        assertEquals(cityIndex, index("address.city"));
        assertEquals(new HashMap<Object, Set<String>>(), index("nothing"));
    }

    @Test
    public void creatingAnIndexTwiceKeepsTheFirstOne() throws Exception {
        engine.createIndex("u", "age");
        Map<Object, Set<String>> first = index("age");
        engine.createIndex("u", "age");
        assertSame(first, index("age"));
    }

    @Test
    public void insertUpdatesExistingIndexes() throws Exception {
        engine.createIndex("u", "age");
        engine.createIndex("u", "address.city");
        engine.insert("u", doc("name", "Dan", "age", 30, "address", doc("city", "SF")));
        engine.insert("u", doc("name", "Eve", "address", doc("city", "LA")));
        engine.insert("u", doc("name", "Fay"));
        engine.insert("u", doc("name", "Gus", "age", 40, "address", doc("city", "LA")));
        Map<Object, Set<String>> ageIndex = new HashMap<>();
        ageIndex.put(25, set("1"));
        ageIndex.put(30, set("2", "4"));
        ageIndex.put(35, set("3"));
        ageIndex.put(40, set("7"));
        assertEquals(ageIndex, index("age"));
        Map<Object, Set<String>> cityIndex = new HashMap<>();
        cityIndex.put("NYC", set("1", "3"));
        cityIndex.put("SF", set("2", "4"));
        cityIndex.put("LA", set("5", "7"));
        assertEquals(cityIndex, index("address.city"));
    }

    @Test
    public void indexedQueriesGiveTheSameAnswersAsScans() {
        List<Document> queries = Arrays.asList(doc("age", 30), doc("age", doc("$eq", 30)), doc("address.city", "NYC"),
            doc("age", 30, "address.city", "NYC"), doc("age", 25, "address.city", "NYC"), doc("age", 99),
            doc("age", doc("$gt", 25)), doc("name", "Bob"), doc("age", doc("$in", Arrays.asList(25, 30))));
        DocumentStoreEngine plain = new DocumentStoreEngine();
        plain.insert("u", doc("name", "Alice", "age", 25, "address", doc("city", "NYC", "zip", "1")));
        plain.insert("u", doc("name", "Bob", "age", 30, "address", doc("city", "SF", "zip", "2")));
        plain.insert("u", doc("name", "Cara", "age", 35, "address", doc("city", "NYC", "zip", "3")));
        engine.createIndex("u", "age");
        engine.createIndex("u", "address.city");
        for (Document q : queries) {
            assertEquals(ids(plain.find("u", q)), find(q));
        }
    }

    @Test
    public void theIndexNarrowsTheCandidatesForEquality() throws Exception {
        engine.createIndex("u", "age");
        engine.createIndex("u", "address.city");
        // a stale index entry shows the index is what supplies the candidates
        index("age").put(30, set("1"));
        assertEquals("", find(doc("age", 30)));
        assertEquals("1", find(doc("age", doc("$eq", 25))));
        index("age").put(25, set("1", "ghost"));
        assertEquals("1", find(doc("age", 25)));
        index("age").put(25, set("1", "2"));
        index("address.city").put("NYC", set("2", "3"));
        assertEquals("", find(doc("age", 25, "address.city", "NYC")));
        assertEquals("3", find(doc("age", doc("$gt", 0), "address.city", "NYC", "name", "Cara")));
        assertEquals("", find(doc("age", 99)));
        // the second index must cut the candidates of the first
        index("age").put(30, set("2"));
        index("address.city").put("SF", set("1"));
        assertEquals("", find(doc("age", 30, "address.city", "SF")));
        // and the other way round, so the result does not depend on which index the map visits first
        index("age").put(30, set("1"));
        index("address.city").put("SF", set("2"));
        assertEquals("", find(doc("age", 30, "address.city", "SF")));
    }

    @Test
    public void theIndexNarrowsTheCandidatesForTheEqOperator() throws Exception {
        engine.createIndex("u", "age");
        engine.createIndex("u", "address.city");
        index("age").put(30, set("1"));
        assertEquals("", find(doc("age", doc("$eq", 30))));
        index("age").put(30, set("2", "3"));
        index("address.city").put("NYC", set("1", "3"));
        assertEquals("", find(doc("age", doc("$eq", 30), "address.city", doc("$eq", "NYC"))));
        index("age").put(35, set("1", "3"));
        assertEquals("3", find(doc("age", doc("$eq", 35), "address.city", doc("$eq", "NYC"))));
        assertEquals("", find(doc("age", doc("$eq", 99))));
        // the second index must cut the candidates of the first
        index("age").put(30, set("2"));
        index("address.city").put("SF", set("1"));
        assertEquals("", find(doc("age", doc("$eq", 30), "address.city", doc("$eq", "SF"))));
    }

    @Test
    public void aMissingIndexKeyGivesNoCandidates() {
        engine.createIndex("u", "age");
        assertEquals("", find(doc("age", 99, "name", "Bob")));
        assertEquals("", find(doc("age", doc("$eq", 99), "name", "Bob")));
    }

    // --- collections and locks ---
    @Test
    public void collectionsAreCreatedOnceAndKeptApart() {
        assertSame(engine.getCollection("u"), engine.getCollection("u"));
        assertNotSame(engine.getCollection("u"), engine.getCollection("other"));
        assertEquals("", ids(engine.find("other", null)));
    }

    @Test
    public void everyCollectionCallHoldsItsLock() throws Exception {
        SpyLock spy = spyOnUsers();
        users.insert(doc("name", "Z"));
        assertEquals("0 0 1 1", spy.reads + " " + spy.readUnlocks + " " + spy.writes + " " + spy.writeUnlocks);
        users.createIndex("age");
        assertEquals("0 0 2 2", spy.reads + " " + spy.readUnlocks + " " + spy.writes + " " + spy.writeUnlocks);
        users.find(doc("name", "Z"), null);
        assertEquals("1 1 2 2", spy.reads + " " + spy.readUnlocks + " " + spy.writes + " " + spy.writeUnlocks);
    }

    @Test
    public void creatingAnExistingIndexStillTakesTheWriteLockOnce() throws Exception {
        users.createIndex("age");
        SpyLock spy = spyOnUsers();
        users.createIndex("age");
        assertEquals("0 0 1 1", spy.reads + " " + spy.readUnlocks + " " + spy.writes + " " + spy.writeUnlocks);
    }

    // --- v2: delete ---
    @Test
    public void deleteRemovesMatchingDocumentsAndReturnsTheCount() {
        assertEquals(2, engine.delete("u", doc("address.city", "NYC")));
        assertEquals("2", find(null));
        assertEquals(0, engine.delete("u", doc("address.city", "NYC")));
        assertEquals(1, engine.delete("u", doc("age", doc("$gt", 0))));
        assertEquals("", find(null));
    }

    @Test
    public void deleteWithoutAMatchChangesNothing() {
        assertEquals(0, engine.delete("u", doc("name", "Nobody")));
        assertEquals("1,2,3", find(null));
    }

    @Test
    public void deleteWithAnEmptyOrNullQueryRemovesEverything() {
        assertEquals(3, engine.delete("u", new Document()));
        assertEquals("", find(null));
        engine.insert("u", doc("x", 1));
        assertEquals(1, engine.delete("u", null));
        assertEquals(0, engine.delete("u", null));
    }

    @Test
    public void deleteUsesTheSameMatchingAsFind() {
        assertEquals(0, engine.delete("u", doc("age", doc("$lt", 99))));
        assertEquals(1, engine.delete("u", doc("age", doc("$gt", 25, "$in", Arrays.asList(30, 99)))));
        assertEquals("1,3", find(null));
    }

    @Test
    public void deleteKeepsIndexesInStep() throws Exception {
        engine.createIndex("u", "age");
        engine.createIndex("u", "address.city");
        engine.delete("u", doc("name", "Alice"));
        Map<Object, Set<String>> ageIndex = new HashMap<>();
        ageIndex.put(30, set("2"));
        ageIndex.put(35, set("3"));
        assertEquals(ageIndex, index("age"));
        Map<Object, Set<String>> cityIndex = new HashMap<>();
        cityIndex.put("NYC", set("3"));
        cityIndex.put("SF", set("2"));
        assertEquals(cityIndex, index("address.city"));
        engine.delete("u", doc("address.city", "NYC"));
        ageIndex.remove(35);
        assertEquals(ageIndex, index("age"));
        cityIndex.remove("NYC");
        assertEquals(cityIndex, index("address.city"));
        assertEquals("", find(doc("age", 25)));
    }

    @Test
    public void deletingOneOfTwoDocumentsWithTheSameIndexedValueKeepsTheOther() throws Exception {
        engine.createIndex("u", "address.city");
        engine.delete("u", doc("name", "Cara"));
        Map<Object, Set<String>> cityIndex = new HashMap<>();
        cityIndex.put("NYC", set("1"));
        cityIndex.put("SF", set("2"));
        assertEquals(cityIndex, index("address.city"));
        assertEquals("1", find(doc("address.city", "NYC")));
    }

    @Test
    public void deleteIgnoresIndexedFieldsTheDocumentLacks() throws Exception {
        engine.createIndex("u", "age");
        engine.insert("u", doc("name", "NoAge"));
        assertEquals(1, engine.delete("u", doc("name", "NoAge")));
        Map<Object, Set<String>> ageIndex = new HashMap<>();
        ageIndex.put(25, set("1"));
        ageIndex.put(30, set("2"));
        ageIndex.put(35, set("3"));
        assertEquals(ageIndex, index("age"));
    }

    @Test
    public void deletedIdsAreNotReusedAndTheCollectionIsCreatedOnDemand() {
        engine.delete("u", new Document());
        assertEquals("4", engine.insert("u", doc("x", 1)));
        assertEquals(0, engine.delete("brand-new", doc("x", 1)));
        assertEquals("", ids(engine.getCollection("brand-new").find(null, null)));
    }

    @Test
    public void deleteHoldsTheWriteLockOnce() throws Exception {
        SpyLock spy = spyOnUsers();
        users.delete(doc("name", "Alice"));
        assertEquals("0 0 1 1", spy.reads + " " + spy.readUnlocks + " " + spy.writes + " " + spy.writeUnlocks);
        assertEquals(0, users.delete(doc("name", "Alice")));
        assertEquals("0 0 2 2", spy.reads + " " + spy.readUnlocks + " " + spy.writes + " " + spy.writeUnlocks);
    }

    // --- v3: $in served from the index ---
    @Test
    public void inQueryUsesTheIndexAndScansOnlyTheCandidates() {
        engine.createIndex("u", "age");
        find(doc("name", "Alice")); // no index on name: scans everything
        assertEquals(3, users.getLastScanned());
        assertEquals("1,3", find(doc("age", doc("$in", Arrays.asList(25, 35)))));
        assertEquals(2, users.getLastScanned());
    }

    @Test
    public void inQueryWithoutAnIndexScansEverything() {
        assertEquals("1,3", find(doc("age", doc("$in", Arrays.asList(25, 35)))));
        assertEquals(3, users.getLastScanned());
    }

    @Test
    public void inIndexAnswersMatchAScan() {
        String expected = find(doc("age", doc("$in", Arrays.asList(25, 35, 99))));
        engine.createIndex("u", "age");
        assertEquals(expected, find(doc("age", doc("$in", Arrays.asList(25, 35, 99)))));
        assertEquals(2, users.getLastScanned());
    }

    @Test
    public void inAcceptsSets() {
        engine.createIndex("u", "age");
        assertEquals("2", find(doc("age", doc("$in", new HashSet<>(Arrays.asList(30))))));
        assertEquals(1, users.getLastScanned());
    }

    @Test
    public void inWithAnEmptyListMatchesNothingAndScansNothing() {
        engine.createIndex("u", "age");
        assertEquals("", find(doc("age", doc("$in", new ArrayList<Object>()))));
        assertEquals(0, users.getLastScanned());
    }

    @Test
    public void inWorksWithImmutableCollections() {
        // List.of / Set.of throw on contains(null); the index path must not call contains on them.
        engine.createIndex("u", "age");
        assertEquals("1,3", find(doc("age", doc("$in", java.util.List.of(25, 35)))));
        assertEquals(2, users.getLastScanned());
        assertEquals("2", find(doc("age", doc("$in", java.util.Set.of(30)))));
        assertEquals(1, users.getLastScanned());
    }

    @Test
    public void inWithAnImmutableCollectionAndAMissingFieldDoesNotThrow() {
        // No index here: matching a document that lacks the field must not call contains(null) on an immutable collection.
        engine.insert("u", doc("name", "NoAge"));
        assertEquals("1,3", find(doc("age", doc("$in", java.util.List.of(25, 35)))));
        assertEquals(4, users.getLastScanned());
    }

    @Test
    public void inWithANullItemSkipsTheIndex() {
        // null is never an index key, but a missing field matches $in [..., null] in a scan.
        engine.createIndex("u", "age");
        engine.insert("u", doc("name", "NoAge"));
        assertEquals("1,4", find(doc("age", doc("$in", Arrays.asList(25, null)))));
        assertEquals(4, users.getLastScanned());
    }

    @Test
    public void inWithANonCollectionValueMatchesNothing() {
        engine.createIndex("u", "age");
        assertEquals("", find(doc("age", doc("$in", 25))));
        assertEquals(3, users.getLastScanned());
    }

    @Test
    public void inIntersectsWithAnotherIndexedField() {
        engine.createIndex("u", "age");
        engine.createIndex("u", "address.city");
        assertEquals("1", find(doc("age", doc("$in", Arrays.asList(25, 30)), "address.city", "NYC")));
        assertEquals("1", find(doc("address.city", "NYC", "age", doc("$in", Arrays.asList(25, 30)))));
        assertEquals(1, users.getLastScanned());
    }

    @Test
    public void staleIndexEntriesAreExaminedButNotReturned() throws Exception {
        // Insert-overwrite leaves the old value's index entry behind (inherited quirk); a stale candidate is scanned, then filtered by matching.
        engine.createIndex("u", "f");
        engine.insert("u", doc("_id", "x", "f", "a"));
        engine.insert("u", doc("_id", "x", "f", "b"));
        Map<Object, Set<String>> expected = new HashMap<>();
        expected.put("a", set("x"));
        expected.put("b", set("x"));
        assertEquals(expected, index("f"));
        assertEquals("", find(doc("f", doc("$in", Arrays.asList("a")))));
        assertEquals(1, users.getLastScanned());
        assertEquals("x", find(doc("f", doc("$in", Arrays.asList("b")))));
        assertEquals(1, users.getLastScanned());
    }

    @Test
    public void inMatchesEqualButNotIdenticalValues() {
        // Equality, not identity: $in must match values that are equals() but not the same object.
        engine.insert("u", doc("name", "Extra", "f", new String("x"), "n", 1000));
        assertEquals("4", find(doc("f", doc("$in", Arrays.asList(new String("x"))))));
        assertEquals("4", find(doc("n", doc("$in", Arrays.asList(Integer.valueOf(1000))))));
        engine.createIndex("u", "f");
        assertEquals("4", find(doc("f", doc("$in", Arrays.asList(new String("x"))))));
        assertEquals(1, users.getLastScanned());
    }

    @Test
    public void lastScannedStartsAtZero() {
        assertEquals(0, users.getLastScanned());
    }

    @Test
    public void lastScannedCountsCandidatesNotMatches() {
        engine.createIndex("u", "age");
        assertEquals("", find(doc("age", doc("$in", Arrays.asList(99)))));
        assertEquals(0, users.getLastScanned());
        assertEquals("", find(doc("age", doc("$in", Arrays.asList(25)), "name", "Nobody")));
        assertEquals(1, users.getLastScanned()); // candidate examined, filtered out by name
    }
}

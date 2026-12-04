import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Tests for the file-system v2-extended track.
class FileSystemV2Test {

    @BeforeEach
    void setUp() {
        FileSystem.resetInstance();
    }

    @AfterEach
    void tearDown() {
        FileSystem.resetInstance();
    }

    // ---- file system core ----

    @Test
    void getInstanceFailsBecauseTheRootDirectoryHasAnEmptyName() {
        // Pinned as current behavior (a real defect): the FileSystem constructor builds the root as new Directory(""),
        // and the entry constructor rejects empty names, so no FileSystem can be created in Java.
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, FileSystem::getInstance);
        assertEquals("Name cannot be null or empty", e.getMessage());
    }

    @Test
    void resetInstanceIsSafeEvenWhenNoInstanceExists() {
        FileSystem.resetInstance();
        FileSystem.resetInstance();
    }

    @Test
    void fileStoresContentAppendsAndReportsSizeAndExtension() {
        File f = new File("notes.txt", "Hello");
        f.append(" World");
        assertEquals("Hello World", f.read());
        assertEquals(11, f.getSize());
        assertEquals("txt", f.getExtension());
        assertEquals("", new File("README").getExtension());
    }

    @Test
    void entryNamesCannotBeEmptyOrContainSeparators() {
        assertThrows(IllegalArgumentException.class, () -> new File(""));
        assertThrows(IllegalArgumentException.class, () -> new File("a/b.txt"));
        assertThrows(IllegalArgumentException.class, () -> new Directory("a\\b"));
    }

    @Test
    void directoryRejectsDuplicateNamesAndSumsChildSizes() {
        Directory dir = new Directory("docs");
        assertTrue(dir.addEntry(new File("a.txt", "1234567890")));
        assertFalse(dir.addEntry(new File("a.txt", "other")));
        assertTrue(dir.addEntry(new File("b.txt", "12345")));
        assertEquals(15, dir.getSize());
        assertEquals(2, dir.getChildCount());
        assertTrue(dir.removeEntry("a.txt"));
        assertEquals(5, dir.getSize());
    }

    @Test
    void directoryPathIsBuiltFromItsParents() {
        Directory home = new Directory("home");
        Directory user = new Directory("user");
        home.addEntry(user);
        File f = new File("a.txt");
        user.addEntry(f);
        assertEquals("/home/user/a.txt", f.getPath());
    }

    // ---- search criteria ----

    @Test
    void searchCriteriaCombinesExtensionAndSize() {
        SearchCriteria crit = new SearchCriteria().withExtension("txt").withMinSize(5);
        assertFalse(crit.matches(new File("a.txt", "12")));
        assertTrue(crit.matches(new File("b.txt", "1234567890")));
        assertFalse(crit.matches(new File("c.md", "1234567890")));
    }

    @Test
    void searchCriteriaNamePatternAndTypeFilters() {
        SearchCriteria crit = new SearchCriteria().withName("re*.md").filesOnly();
        assertTrue(crit.matches(new File("readme.md")));
        assertFalse(crit.matches(new File("readme.txt")));
        assertFalse(crit.matches(new Directory("readme.md")));
        assertTrue(new SearchCriteria().directoriesOnly().matches(new Directory("d")));
    }

    @Test
    void searchCriteriaSizeRangeIsInclusive() {
        SearchCriteria crit = new SearchCriteria().withSizeRange(3, 5);
        assertTrue(crit.matches(new File("a", "123")));
        assertTrue(crit.matches(new File("a", "12345")));
        assertFalse(crit.matches(new File("a", "12")));
        assertFalse(crit.matches(new File("a", "123456")));
    }

    @Test
    void extensionFilterNeverMatchesADirectory() {
        assertFalse(new SearchCriteria().withExtension("txt").matches(new Directory("x.txt")));
    }

    // ---- metadata ----

    @Test
    void metadataKeepsTheOwnerOnCopyAndHasNoGroup() {
        Metadata meta = new Metadata("alice");
        assertEquals("alice", meta.getOwner());
        assertEquals("alice", meta.copy().getOwner());
        meta.setOwner("bob");
        assertEquals("bob", meta.getOwner());
        for (java.lang.reflect.Method m : Metadata.class.getDeclaredMethods()) {
            assertNotEquals("getGroup", m.getName());
        }
    }

    @Test
    void updateModifiedDoesNotMoveTimeBackwards() {
        Metadata meta = new Metadata("alice");
        java.time.LocalDateTime before = meta.getModifiedAt();
        meta.updateModified();
        assertFalse(meta.getModifiedAt().isBefore(before));
    }
}

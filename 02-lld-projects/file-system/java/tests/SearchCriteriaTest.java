import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class SearchCriteriaTest {

    @Test
    public void testMatchesFileWithCorrectExtension() {
        SearchCriteria criteria = new SearchCriteria().withExtension("txt");
        File file = new File("test.txt", "content");
        
        Assertions.assertTrue(criteria.matches(file), "Should match file with .txt extension");
    }

    @Test
    public void testMatchesEmptyCriteriaAgainstDirectory() {
        SearchCriteria criteria = new SearchCriteria();
        Directory dir = new Directory("myDir");
        
        Assertions.assertTrue(criteria.matches(dir), "Empty criteria should match a directory");
    }

    @Test
    public void testFilesOnlyRejectsDirectory() {
        SearchCriteria criteria = new SearchCriteria().filesOnly();
        Directory dir = new Directory("myDir");
        
        Assertions.assertFalse(criteria.matches(dir), "Files only criteria should reject a directory");
    }
}

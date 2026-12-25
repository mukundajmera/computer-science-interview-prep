import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class TrieNodeTest {

    @Test
    public void testTrieNodeInitialization() {
        TrieNode node = new TrieNode();
        Assertions.assertNotNull(node.getChildren());
        Assertions.assertEquals(0, node.getChildren().size());
        Assertions.assertFalse(node.isTerminal());
        Assertions.assertEquals(0L, node.getFrequency());
        Assertions.assertNotNull(node.getTopSuggestions());
    }

    @Test
    public void testSettersAndGetters() {
        TrieNode node = new TrieNode();
        node.setTerminal(true);
        node.setFrequency(100L);
        
        List<TrieNode.Suggestion> suggestions = new ArrayList<>();
        suggestions.add(new TrieNode.Suggestion("test", 100L));
        node.setTopSuggestions(suggestions);

        Assertions.assertTrue(node.isTerminal());
        Assertions.assertEquals(100L, node.getFrequency());
        Assertions.assertEquals(1, node.getTopSuggestions().size());
        Assertions.assertEquals("test", node.getTopSuggestions().get(0).getQuery());
    }

    @Test
    public void testSuggestionNullHandling() {
        TrieNode node = new TrieNode();
        // The class does not explicitly forbid null, but setting it should be reflected
        node.setTopSuggestions(null);
        Assertions.assertNull(node.getTopSuggestions());
    }
}

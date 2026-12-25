import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class TrieNodeV2Test {

    @Test
    public void testNodeInitialization() {
        TrieNodeV2 node = new TrieNodeV2();
        Assertions.assertFalse(node.isTerminal(), "New node should not be terminal");
        Assertions.assertEquals(0, node.getFrequency(), "New node frequency should be 0");
        Assertions.assertNotNull(node.getChildren(), "Children map should be initialized");
        Assertions.assertTrue(node.getChildren().isEmpty(), "Children map should be empty");
    }

    @Test
    public void testSuggestionHandling() {
        TrieNodeV2 node = new TrieNodeV2();
        List<TrieNodeV2.Suggestion> suggestions = new ArrayList<>();
        suggestions.add(new TrieNodeV2.Suggestion("test", 10L));
        
        node.setTopSuggestions(suggestions);
        
        Assertions.assertEquals(1, node.getTopSuggestions().size());
        Assertions.assertEquals("test", node.getTopSuggestions().get(0).getQuery());
        Assertions.assertEquals(10L, node.getTopSuggestions().get(0).getFrequency());
    }

    @Test
    public void testTerminalStateAndFrequency() {
        TrieNodeV2 node = new TrieNodeV2();
        node.setTerminal(true);
        node.setFrequency(500L);
        
        Assertions.assertTrue(node.isTerminal());
        Assertions.assertEquals(500L, node.getFrequency());
    }
}

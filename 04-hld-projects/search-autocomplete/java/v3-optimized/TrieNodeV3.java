import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v3 trie node: parity copy of v2's TrieNodeV2 (precomputed top-k at
 * every node) so the v3 track is self-contained. See
 * AutocompleteServiceV3 for the v3 improvement list.
 */
public class TrieNodeV3 {
    public static class Suggestion {
        private final String query;
        private final long frequency;

        public Suggestion(String query, long frequency) {
            this.query = query;
            this.frequency = frequency;
        }

        public String getQuery() {
            return query;
        }

        public long getFrequency() {
            return frequency;
        }
    }

    private final Map<Character, TrieNodeV3> children;
    private boolean isTerminal;
    private long frequency;
    private List<Suggestion> topSuggestions;

    public TrieNodeV3() {
        this.children = new HashMap<>();
        this.isTerminal = false;
        this.frequency = 0;
        this.topSuggestions = new ArrayList<>();
    }

    public Map<Character, TrieNodeV3> getChildren() {
        return children;
    }

    public boolean isTerminal() {
        return isTerminal;
    }

    public void setTerminal(boolean terminal) {
        isTerminal = terminal;
    }

    public long getFrequency() {
        return frequency;
    }

    public void setFrequency(long frequency) {
        this.frequency = frequency;
    }

    public List<Suggestion> getTopSuggestions() {
        return topSuggestions;
    }

    public void setTopSuggestions(List<Suggestion> topSuggestions) {
        this.topSuggestions = topSuggestions;
    }
}

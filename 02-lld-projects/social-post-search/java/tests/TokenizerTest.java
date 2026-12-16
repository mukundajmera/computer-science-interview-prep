package v2_extended;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.Arrays;

public class TokenizerTest {

    @Test
    public void testTokenizeNormalInput() {
        List<String> result = Tokenizer.tokenize("Hello World");
        Assertions.assertEquals(Arrays.asList("hello", "world"), result);
    }

    @Test
    public void testTokenizeNullOrEmptyInput() {
        Assertions.assertEquals(0, Tokenizer.tokenize(null).size(), "Should return empty list for null input");
        Assertions.assertEquals(0, Tokenizer.tokenize("").size(), "Should return empty list for empty string");
        Assertions.assertEquals(0, Tokenizer.tokenize("   ").size(), "Should return empty list for whitespace input");
    }

    @Test
    public void testTokenizeRejectsStopWordsAndPunctuation() {
        // "the", "is" are stop words. Punctuation should be ignored.
        List<String> result = Tokenizer.tokenize("The quick, brown fox is jumping!");
        List<String> expected = Arrays.asList("quick", "brown", "fox", "jumping");
        Assertions.assertEquals(expected, result, "Should filter out stop words and ignore punctuation");
    }
}

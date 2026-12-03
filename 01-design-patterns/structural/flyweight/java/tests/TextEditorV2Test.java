import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class TextEditorV2Test {

    @BeforeEach
    void resetFactory() {
        CharacterStyleFactory.reset();
    }

    @Test
    @DisplayName("Document reuses character styles across many glyphs")
    void testStyleReuse() {
        TextDocument document = new TextDocument();
        document.append("Fly", "Inter", 14, "black");
        document.append("weight", "Inter", 14, "black");
        document.append("!", "Inter", 18, "red");
        assertEquals(10, document.getGlyphCount());
        assertEquals(2, document.getStyleCount());
        String[] line = document.renderLine(0).split(" ");
        assertEquals("F@(0,0)[Inter/14/black]", line[0]);
        assertEquals("!@(9,0)[Inter/18/red]", line[line.length - 1]);
    }

    @Test
    @DisplayName("Factory returns the same object for equal intrinsic state")
    void testFactoryIdentity() {
        CharacterStyle a = CharacterStyleFactory.getStyle("Inter", 12, "black");
        CharacterStyle b = CharacterStyleFactory.getStyle("Inter", 12, "black");
        CharacterStyle c = CharacterStyleFactory.getStyle("Inter", 13, "black");
        assertSame(a, b);
        assertNotSame(a, c);
        assertEquals(2, CharacterStyleFactory.getStyleCount());
    }

    @Test
    @DisplayName("newLine resets x and advances y for renderLine")
    void testNewLine() {
        TextDocument document = new TextDocument();
        document.append("ab", "Inter", 12, "black");
        document.newLine();
        document.append("c", "Inter", 12, "black");
        assertEquals("a@(0,0)[Inter/12/black] b@(1,0)[Inter/12/black]", document.renderLine(0));
        assertEquals("c@(0,1)[Inter/12/black]", document.renderLine(1));
    }

    @Test
    @DisplayName("renderLine of an unused line is empty")
    void testEmptyLine() {
        TextDocument document = new TextDocument();
        document.append("a", "Inter", 12, "black");
        assertEquals("", document.renderLine(5));
        assertEquals("", new TextDocument().renderLine(0));
    }

    @Test
    @DisplayName("Appending empty text adds a style but no glyphs")
    void testEmptyAppend() {
        TextDocument document = new TextDocument();
        document.append("", "Inter", 12, "black");
        assertEquals(0, document.getGlyphCount());
        assertEquals(1, document.getStyleCount());
    }

    @Test
    @DisplayName("The style pool is shared by every document until reset")
    void testPoolIsGlobal() {
        // Pinned as current behavior: the Java factory is static, so two documents share one pool.
        TextDocument first = new TextDocument();
        TextDocument second = new TextDocument();
        first.append("a", "Inter", 12, "black");
        second.append("b", "Inter", 12, "black");
        assertEquals(1, first.getStyleCount());
        assertEquals(1, second.getStyleCount());
        CharacterStyleFactory.reset();
        assertEquals(0, second.getStyleCount());
    }
}

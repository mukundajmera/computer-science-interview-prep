import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import visitor.v2.DocumentExportVisitorDemo.*;

public class DocumentExportV2Test {

    private List<DocumentElement> buildDocument() {
        return List.of(
            new Heading("Overview", 2),
            new Paragraph("Welcome to the platform."),
            new CodeBlock("echo hello", "bash"),
            new Hyperlink("Home", "https://home.io")
        );
    }

    @Test
    @DisplayName("Markdown export renders every element type")
    void testMarkdownExport() {
        MarkdownExportVisitor visitor = new MarkdownExportVisitor();
        for (DocumentElement element : buildDocument()) {
            element.accept(visitor);
        }
        String out = visitor.getExportedOutput();
        assertTrue(out.startsWith("## Overview"));
        assertTrue(out.contains("Welcome to the platform."));
        assertTrue(out.contains("```bash\necho hello\n```"));
        assertTrue(out.contains("[Home](https://home.io)"));
    }

    @Test
    @DisplayName("HTML export renders every element type, one per line")
    void testHtmlExport() {
        HtmlExportVisitor visitor = new HtmlExportVisitor();
        for (DocumentElement element : buildDocument()) {
            element.accept(visitor);
        }
        assertEquals(
            String.join("\n",
                "<h2>Overview</h2>",
                "<p>Welcome to the platform.</p>",
                "<pre><code class=\"language-bash\">echo hello</code></pre>",
                "<a href=\"https://home.io\">Home</a>"),
            visitor.getExportedOutput());
    }

    @Test
    @DisplayName("The same elements give different output per visitor")
    void testVisitorsDiffer() {
        MarkdownExportVisitor md = new MarkdownExportVisitor();
        HtmlExportVisitor html = new HtmlExportVisitor();
        for (DocumentElement element : buildDocument()) {
            element.accept(md);
            element.accept(html);
        }
        assertNotEquals(md.getExportedOutput(), html.getExportedOutput());
    }

    @Test
    @DisplayName("Heading level is clamped to 1 through 6")
    void testHeadingLevelClamped() {
        assertEquals(1, new Heading("Low", 0).getLevel());
        assertEquals(6, new Heading("High", 9).getLevel());
        MarkdownExportVisitor md = new MarkdownExportVisitor();
        new Heading("High", 9).accept(md);
        assertEquals("###### High", md.getExportedOutput());
    }

    @Test
    @DisplayName("Null heading text is rejected and an empty export is empty")
    void testNullTextAndEmptyExport() {
        assertThrows(NullPointerException.class, () -> new Heading(null, 1));
        assertEquals("", new MarkdownExportVisitor().getExportedOutput());
    }
}

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Collections;
import java.util.List;

import builder.v2.DocumentDirectorDemo.*;

public class DocumentDirectorV2Test {

    @Test
    @DisplayName("HTML report has title, sections and footer")
    void testHtmlReport() {
        DocumentDirector director = new DocumentDirector(new HtmlDocumentBuilder());
        String out = director.constructReport("Audit", List.of("Cache ok", "Latency down"), "Signed");
        assertTrue(out.startsWith("<article>"));
        assertTrue(out.contains("<h1>Audit</h1>"));
        assertTrue(out.contains("<h2>Finding 1</h2>") && out.contains("<p>Cache ok</p>"));
        assertTrue(out.contains("<h2>Finding 2</h2>"));
        assertTrue(out.contains("<footer>Signed</footer>"));
        assertTrue(out.endsWith("</article>"));
    }

    @Test
    @DisplayName("The same director drives a swapped builder")
    void testSwappedBuilder() {
        DocumentDirector director = new DocumentDirector(new HtmlDocumentBuilder());
        director.changeBuilder(new MarkdownDocumentBuilder());
        String out = director.constructSummary("Brief", "All good.");
        assertTrue(out.startsWith("# Brief"));
        assertTrue(out.contains("## Executive Summary"));
        assertTrue(out.contains("All good."));
        assertTrue(out.endsWith("*Confidential*"));
        assertFalse(out.contains("<article>"));
    }

    @Test
    @DisplayName("Construction resets the builder between documents")
    void testResetBetweenDocuments() {
        DocumentDirector director = new DocumentDirector(new MarkdownDocumentBuilder());
        director.constructReport("First", List.of("a"), "one");
        String second = director.constructReport("Second", Collections.emptyList(), "two");
        assertFalse(second.contains("First"));
        assertFalse(second.contains("## Finding"));
    }

    @Test
    @DisplayName("Empty title and footer are omitted")
    void testEmptyPartsOmitted() {
        String html = new HtmlDocumentBuilder().setTitle("").setFooter("").getResult();
        assertEquals("<article>\n</article>", html);
        assertEquals("", new MarkdownDocumentBuilder().getResult());
    }

    @Test
    @DisplayName("Null builder is rejected and null text becomes empty")
    void testNullHandling() {
        assertThrows(IllegalArgumentException.class, () -> new DocumentDirector(null));
        DocumentDirector director = new DocumentDirector(new HtmlDocumentBuilder());
        assertThrows(IllegalArgumentException.class, () -> director.changeBuilder(null));
        String html = new HtmlDocumentBuilder().addSection(null, null).getResult();
        assertTrue(html.contains("<h2></h2>") && html.contains("<p></p>"));
    }
}

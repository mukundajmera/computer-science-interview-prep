package v2_extended;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class CrawlResultTest {

    @Test
    public void testCrawlResultInitializationWithValidData() {
        String url = "http://example.com";
        int status = 200;
        String content = "<html></html>";
        List<String> links = new ArrayList<>();
        links.add("http://example.com/page1");
        String hash = "abc123hash";
        long time = 123456789L;

        CrawlResult result = new CrawlResult(url, status, content, links, hash, time);

        Assertions.assertEquals(url, result.getUrl());
        Assertions.assertEquals(status, result.getStatusCode());
        Assertions.assertEquals(content, result.getContent());
        Assertions.assertEquals(links, result.getLinks());
        Assertions.assertEquals(hash, result.getContentHash());
        Assertions.assertEquals(time, result.getFetchedAt());
    }

    @Test
    public void testCrawlResultWithEmptyInputs() {
        CrawlResult result = new CrawlResult("", 0, "", new ArrayList<>(), "", 0L);

        Assertions.assertEquals("", result.getUrl());
        Assertions.assertEquals(0, result.getStatusCode());
        Assertions.assertEquals(0, result.getLinks().size());
    }

    @Test
    public void testCrawlResultConstructorOverload() {
        String url = "http://test.com";
        List<String> links = new ArrayList<>();
        
        CrawlResult result = new CrawlResult(url, 200, "content", links);

        Assertions.assertEquals(url, result.getUrl());
        Assertions.assertEquals("", result.getContentHash());
        Assertions.assertEquals(0L, result.getFetchedAt());
    }
}

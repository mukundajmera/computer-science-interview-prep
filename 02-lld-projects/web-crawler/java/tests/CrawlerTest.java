package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CrawlerTest {

    @Test
    public void testCrawlerProcessesValidSeed() {
        ShardQueue queue = new ShardQueue();
        FingerprintStore store = new FingerprintStore();
        BackpressureController backpressure = new BackpressureController(10);
        Map<String, String> graph = new HashMap<>();
        graph.put("http://example.com/", "<html></html>");
        UrlFetcher fetcher = new UrlFetcher(graph);
        HtmlParser parser = new HtmlParser();
        UrlCanonicalizer canonicalizer = new UrlCanonicalizer();
        PolitenessPolicy politeness = new PolitenessPolicy(0);
        RobotsPolicy robots = new RobotsPolicy();

        Crawler crawler = new Crawler(queue, store, backpressure, fetcher, parser, canonicalizer, politeness, robots);
        List<String> seeds = new ArrayList<>();
        seeds.add("http://example.com/");
        
        crawler.start(seeds, "example.com", 1, 1);
        
        Assertions.assertEquals(1, crawler.getCompleted().size());
        Assertions.assertEquals("http://example.com/", crawler.getCompleted().get(0));
    }

    @Test
    public void testCrawlerWithEmptySeedsDoesNothing() {
        ShardQueue queue = new ShardQueue();
        FingerprintStore store = new FingerprintStore();
        BackpressureController backpressure = new BackpressureController(10);
        UrlFetcher fetcher = new UrlFetcher();
        HtmlParser parser = new HtmlParser();
        UrlCanonicalizer canonicalizer = new UrlCanonicalizer();
        PolitenessPolicy politeness = new PolitenessPolicy(0);
        RobotsPolicy robots = new RobotsPolicy();

        Crawler crawler = new Crawler(queue, store, backpressure, fetcher, parser, canonicalizer, politeness, robots);
        
        crawler.start(new ArrayList<>(), "example.com", 0, 1);
        
        Assertions.assertEquals(0, crawler.getCompleted().size());
    }

    @Test
    public void testCrawlerRejectsInvalidUrlFetch() {
        ShardQueue queue = new ShardQueue();
        FingerprintStore store = new FingerprintStore();
        BackpressureController backpressure = new BackpressureController(10);
        // Fetcher throws RuntimeException for missing URLs
        UrlFetcher fetcher = new UrlFetcher(new HashMap<>());
        HtmlParser parser = new HtmlParser();
        UrlCanonicalizer canonicalizer = new UrlCanonicalizer();
        PolitenessPolicy politeness = new PolitenessPolicy(0);
        RobotsPolicy robots = new RobotsPolicy();

        Crawler crawler = new Crawler(queue, store, backpressure, fetcher, parser, canonicalizer, politeness, robots);
        List<String> seeds = new ArrayList<>();
        seeds.add("http://missing.com/");
        
        // The crawler catches exceptions internally, so it should complete the task without crashing
        // but the fetcher will fail.
        crawler.start(seeds, "missing.com", 1, 1);
        
        Assertions.assertEquals(1, crawler.getCompleted().size());
        Assertions.assertEquals("http://missing.com/", crawler.getCompleted().get(0));
    }
}

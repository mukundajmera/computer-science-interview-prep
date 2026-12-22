package v2_extended;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConcurrentCrawlerTest {

    @Test
    public void testStartWithValidSeedUrl() throws InterruptedException {
        UrlCanonicalizer canonicalizer = new UrlCanonicalizer();
        RobotsPolicy robots = new RobotsPolicy();
        PolitenessPolicy politeness = new PolitenessPolicy(0);
        HostRateLimiter rateLimiter = new HostRateLimiter(1);
        ContentDeduplicator deduplicator = new ContentDeduplicator();
        
        Map<String, String> graph = new HashMap<>();
        graph.put("http://example.com/", "<html></html>");
        UrlFetcher fetcher = new UrlFetcher(graph);
        HtmlParser parser = new HtmlParser();

        ConcurrentCrawler crawler = new ConcurrentCrawler(canonicalizer, robots, politeness, rateLimiter, deduplicator, fetcher, parser);
        
        List<String> seeds = new ArrayList<>();
        seeds.add("http://example.com/");
        
        crawler.start(seeds, 0, 1);
        
        List<CrawlResult> results = crawler.getResults();
        Assertions.assertEquals(1, results.size());
        Assertions.assertEquals("http://example.com/", results.get(0).getUrl());
        Assertions.assertEquals(200, results.get(0).getStatusCode());
    }

    @Test
    public void testStartWithEmptySeedList() throws InterruptedException {
        ConcurrentCrawler crawler = new ConcurrentCrawler(
            new UrlCanonicalizer(), new RobotsPolicy(), new PolitenessPolicy(0),
            new HostRateLimiter(1), new ContentDeduplicator(), new UrlFetcher(), new HtmlParser()
        );
        
        crawler.start(new ArrayList<>(), 0, 1);
        
        Assertions.assertEquals(0, crawler.getResults().size());
    }

    @Test
    public void testStartWithInvalidUrlThrowsException() {
        // The fetcher throws a RuntimeException when the URL is not in the map
        UrlCanonicalizer canonicalizer = new UrlCanonicalizer();
        RobotsPolicy robots = new RobotsPolicy();
        PolitenessPolicy politeness = new PolitenessPolicy(0);
        HostRateLimiter rateLimiter = new HostRateLimiter(1);
        ContentDeduplicator deduplicator = new ContentDeduplicator();
        UrlFetcher fetcher = new UrlFetcher(new HashMap<>());
        HtmlParser parser = new HtmlParser();

        ConcurrentCrawler crawler = new ConcurrentCrawler(canonicalizer, robots, politeness, rateLimiter, deduplicator, fetcher, parser);
        
        List<String> seeds = new ArrayList<>();
        seeds.add("http://unknown.com/");
        
        // The crawler catches RuntimeException internally and sets status to 404
        try {
            crawler.start(seeds, 0, 1);
        } catch (InterruptedException e) {
            Assertions.fail("Interrupted");
        }
        
        List<CrawlResult> results = crawler.getResults();
        Assertions.assertEquals(1, results.size());
        Assertions.assertEquals(404, results.get(0).getStatusCode());
    }
}

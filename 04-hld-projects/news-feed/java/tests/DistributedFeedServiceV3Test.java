import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class DistributedFeedServiceV3Test {

    private InMemoryPostRepository postRepository;
    private InMemoryFollowRepository followRepository;
    private InMemoryFeedCache feedCache;
    private EngagementRanker feedRanker;
    private DistributedFeedService feedService;

    @BeforeEach
    void setUp() {
        postRepository = new InMemoryPostRepository();
        followRepository = new InMemoryFollowRepository();
        feedCache = new InMemoryFeedCache();
        feedRanker = new EngagementRanker();
        feedService = new DistributedFeedService(postRepository, followRepository, feedCache, feedRanker);
    }

    @AfterEach
    void tearDown() {
        if (feedService != null) {
            feedService.shutdown();
        }
    }

    @Test
    void testHybridFanoutForRegularUser() throws InterruptedException {
        feedService.follow("userB", "userA");
        Post post = feedService.createPost("userA", "Post A");
        
        Thread.sleep(100);
        
        List<Post> feed = feedService.getFeed("userB", null, 10);
        assertEquals(1, feed.size());
        assertEquals(post.getPostId(), feed.get(0).getPostId());
    }

    @Test
    void testJustBelowCelebrityThresholdFansOutToAllFollowers() throws InterruptedException {
        // 9999 followers is one below CELEBRITY_THRESHOLD (10000): a regular
        // user, so every follower's cache receives the post (not just 1000).
        for (int i = 0; i < 9999; i++) {
            followRepository.addFollow("user_" + i, "userA");
        }

        feedService.createPost("userA", "Just below threshold");

        long maxScore = System.currentTimeMillis() + 10000;
        int cachedCount = 0;
        for (int attempt = 0; attempt < 100; attempt++) {
            cachedCount = 0;
            for (int i = 0; i < 9999; i++) {
                if (!feedCache.getFeed("user_" + i, maxScore, 10).isEmpty()) {
                    cachedCount++;
                }
            }
            if (cachedCount == 9999) {
                break;
            }
            Thread.sleep(50);
        }
        assertEquals(9999, cachedCount);
    }

    @Test
    void testCelebrityThresholdBoundaryHybridFanout() throws InterruptedException {
        // Exactly CELEBRITY_THRESHOLD (10000) followers counts as a celebrity:
        // the post is pushed only to the first 1000 followers (the super-fan
        // limit; getTopEngagedFollowers has no engagement data and takes the
        // first 1000 of a HashSet, so which users get it is not asserted) and
        // everyone else gets it on read. Kills boundary mutants of the
        // threshold comparisons and of the super-fan limit.
        for (int i = 0; i < 10000; i++) {
            followRepository.addFollow("user_" + i, "userA");
        }

        Post post = feedService.createPost("userA", "Boundary celeb post");
        Thread.sleep(300);

        long maxScore = System.currentTimeMillis() + 10000;
        int cachedCount = 0;
        String uncachedUser = null;
        for (int i = 0; i < 10000; i++) {
            String userId = "user_" + i;
            if (feedCache.getFeed(userId, maxScore, 10).isEmpty()) {
                if (uncachedUser == null) {
                    uncachedUser = userId;
                }
            } else {
                cachedCount++;
            }
        }
        assertEquals(1000, cachedCount);
        assertNotNull(uncachedUser);

        // A follower outside the pushed set still sees the post, fetched on read.
        List<Post> feed = feedService.getFeed(uncachedUser, null, 10);
        assertEquals(1, feed.size());
        assertEquals(post.getPostId(), feed.get(0).getPostId());
    }

    @Test
    void testHybridFanoutForCelebrity() throws InterruptedException {
        // userA becomes a celebrity
        for (int i = 0; i < 10001; i++) {
            followRepository.addFollow("user_" + i, "userA");
        }
        
        Post post = feedService.createPost("userA", "Celeb Post");
        Thread.sleep(100);
        
        // user_0 follows userA, get feed fetches it
        List<Post> feed = feedService.getFeed("user_0", null, 10);
        assertEquals(1, feed.size());
        assertEquals(post.getPostId(), feed.get(0).getPostId());
    }

    @Test
    void testFeedRanking() throws InterruptedException {
        feedService.follow("userB", "userA");
        
        // Post 1: old, low engagement
        Post post1 = feedService.createPost("userA", "Post 1");
        
        Thread.sleep(10);
        
        // Post 2: new, but let's say it will be treated normally.
        Post post2 = feedService.createPost("userA", "Post 2");
        
        Thread.sleep(100);
        
        List<Post> feed = feedService.getFeed("userB", null, 10);
        assertEquals(2, feed.size());
        
        // Since recency is king and engagement is 0, newest should be first
        assertEquals(post2.getPostId(), feed.get(0).getPostId());
        assertEquals(post1.getPostId(), feed.get(1).getPostId());
    }
}

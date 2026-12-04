import java.lang.reflect.Field;
import java.util.Map;

/**
 * Tests for the v2 SlidingWindowRateLimiter: per-user sliding window counter,
 * weighted previous window, retry-after and statistics. Plain main() test in
 * the default package, matching the existing RateLimiterTest style.
 *
 * The implementation reads System.currentTimeMillis() directly and has no
 * clock seam. Instead of sleeping, tests move a user's private windowStart
 * back in time by reflection, which places the next call at an exact window
 * position (within a few milliseconds of real time).
 */
public class SlidingWindowRateLimiterV2Test {

    public static void main(String[] args) throws Exception {
        System.out.println("Running SlidingWindowRateLimiterV2Test...");
        allowsUpToMaxThenRejects();
        usersHaveIndependentWindows();
        previousWindowIsWeightedByOverlap();
        twoExpiredWindowsResetTheUser();
        limitOfOneRejectsAtCountEqualToLimit();
        statsTrackAllowedRejectedAndRate();
        System.out.println("SlidingWindowRateLimiterV2Test passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkEquals(long expected, long actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + ": expected " + expected + " got " + actual);
        }
    }

    /** Moves the named user's window start back by the given milliseconds. */
    @SuppressWarnings("unchecked")
    private static void ageWindow(SlidingWindowRateLimiter limiter, String userId, long ms)
            throws Exception {
        Field mapField = SlidingWindowRateLimiter.class.getDeclaredField("userWindows");
        mapField.setAccessible(true);
        Map<String, Object> windows = (Map<String, Object>) mapField.get(limiter);
        Object window = windows.get(userId);
        Field start = window.getClass().getDeclaredField("windowStart");
        start.setAccessible(true);
        start.setLong(window, start.getLong(window) - ms);
    }

    private static void allowsUpToMaxThenRejects() {
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(3, 10);
        SlidingWindowRateLimiter.RateLimitResult r1 = limiter.tryAcquire("u");
        SlidingWindowRateLimiter.RateLimitResult r2 = limiter.tryAcquire("u");
        SlidingWindowRateLimiter.RateLimitResult r3 = limiter.tryAcquire("u");
        SlidingWindowRateLimiter.RateLimitResult r4 = limiter.tryAcquire("u");
        check(r1.isAllowed() && r2.isAllowed() && r3.isAllowed(), "first three allowed");
        check(!r4.isAllowed(), "fourth rejected");
        checkEquals(2, r1.getRemaining(), "remaining after 1st");
        checkEquals(1, r2.getRemaining(), "remaining after 2nd");
        checkEquals(0, r3.getRemaining(), "remaining after 3rd");
        checkEquals(0, r4.getRemaining(), "remaining when rejected");
        checkEquals(3, r4.getLimit(), "limit");
        // Pinned as current behavior: retry-after on a rejection is the
        // previous-window weight times the window, about the full 10000ms at
        // the start of the first window.
        check(r4.getRetryAfterMs() > 9000 && r4.getRetryAfterMs() <= 10000,
                "rejected retryAfterMs " + r4.getRetryAfterMs());
        // Pinned as current behavior: for an allowed request the java
        // retryAfterMs field carries the time until the window resets (about
        // 10000ms), while the python v2 limiter reports 0 here.
        check(r1.getRetryAfterMs() > 9000 && r1.getRetryAfterMs() <= 10000,
                "allowed retryAfterMs " + r1.getRetryAfterMs());
    }

    private static void usersHaveIndependentWindows() {
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(1, 10);
        check(limiter.tryAcquire("alice").isAllowed(), "alice first");
        check(!limiter.tryAcquire("alice").isAllowed(), "alice second");
        check(limiter.tryAcquire("bob").isAllowed(), "bob first");
    }

    private static void previousWindowIsWeightedByOverlap() throws Exception {
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(10, 10);
        for (int i = 0; i < 10; i++) {
            check(limiter.tryAcquire("u").isAllowed(), "fill request " + i);
        }
        check(!limiter.tryAcquire("u").isAllowed(), "full before sliding");
        // 15.5s after the window start: the window slides once and the call
        // lands 5.5s into the new window. Previous weight is about 0.45, so
        // the previous 10 requests count as about 4.5.
        ageWindow(limiter, "u", 15500);
        SlidingWindowRateLimiter.RateLimitResult first = limiter.tryAcquire("u");
        check(first.isAllowed(), "first request after slide");
        checkEquals(5, first.getRemaining(), "remaining: 10 - (long)4.5 - 1");
        // Weighted counts 5.5, 6.5, 7.5, 8.5, 9.5 are under 10: five more.
        for (int i = 0; i < 5; i++) {
            check(limiter.tryAcquire("u").isAllowed(), "weighted request " + i);
        }
        SlidingWindowRateLimiter.RateLimitResult rejected = limiter.tryAcquire("u");
        check(!rejected.isAllowed(), "weighted count reached the limit");
        check(rejected.getRetryAfterMs() > 4000 && rejected.getRetryAfterMs() < 5500,
                "retryAfterMs near 0.45 * 10000: " + rejected.getRetryAfterMs());
    }

    private static void twoExpiredWindowsResetTheUser() throws Exception {
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(3, 10);
        for (int i = 0; i < 3; i++) {
            limiter.tryAcquire("u");
        }
        check(!limiter.tryAcquire("u").isAllowed(), "full before expiry");
        ageWindow(limiter, "u", 15000); // next call slides once: previous holds 3
        check(limiter.tryAcquire("u").isAllowed(), "allowed after one slide");
        ageWindow(limiter, "u", 30000); // both windows are over now
        SlidingWindowRateLimiter.RateLimitResult fresh = limiter.tryAcquire("u");
        check(fresh.isAllowed(), "allowed after both windows expired");
        checkEquals(2, fresh.getRemaining(), "prevCount reset to 0, not 3");
    }

    private static void limitOfOneRejectsAtCountEqualToLimit() {
        // The check is weightedCount < max, so a count equal to the limit is
        // already rejected (edge case: limit of 1).
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(1, 60);
        check(limiter.tryAcquire("u").isAllowed(), "first allowed");
        check(!limiter.tryAcquire("u").isAllowed(), "second rejected");
    }

    private static void statsTrackAllowedRejectedAndRate() {
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(2, 10);
        check(limiter.getStats().getAcceptanceRate() == 100.0, "no traffic means 100%");
        limiter.tryAcquire("u");
        limiter.tryAcquire("u");
        limiter.tryAcquire("u");
        SlidingWindowRateLimiter.Stats stats = limiter.getStats();
        checkEquals(2, stats.getAllowed(), "allowed count");
        checkEquals(1, stats.getRejected(), "rejected count");
        check(Math.abs(stats.getAcceptanceRate() - 200.0 / 3) < 1e-9, "acceptance rate");
    }
}

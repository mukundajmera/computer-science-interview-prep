package tests;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import v2_extended.CircuitBreaker;
import v2_extended.Request;
import v2_extended.Response;
import v3_optimized.ApiGatewaySimulatorV3;
import v3_optimized.ConnectionPoolV3;
import v3_optimized.TieredRateLimiterV3;

/**
 * Main-style test runner (this project does not use JUnit; v1 and v2
 * tests are mains too). Run: java -cp /tmp/at-061-out tests.ApiGatewaySimulatorV3Test
 */
public class ApiGatewaySimulatorV3Test {

    private static class FakeClock implements v2_extended.TimeSource {
        long now = 1_000_000L;
        public long nowMillis() { return now; }
        void advance(long millis) { now += millis; }
    }

    private static ApiGatewaySimulatorV3 makeGateway(CircuitBreaker breaker) {
        return new ApiGatewaySimulatorV3(
                2, 500L, millis -> {}, new Random(7), breaker,
                null, null, new HashMap<>(), 100, () -> 0L);
    }

    private static Request authedRequest() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer valid-token");
        return new Request("/api/v1/data", headers);
    }

    public static void main(String[] args) {
        testNormalTrace();
        testMissingAuthorizationReturns401();
        testOpenBreakerFastFails503();
        testInternalHeadersScrubbedBeforeForwarding();
        testRetryExhaustedReturns502();
        testBatchCappedPerTier();
        testLocalBatchServesWithoutCentralCalls();
        testExhaustedQuotaRejects();
        testGateway429WhenQuotaGone();
        testPoolReusesIdleConnections();
        testPoolIsBounded();
        testGateway503WhenPoolExhaustedThenRecovers();
        testRouteTimeoutReturns504();
        testRouteWithinTimeoutPasses();
        testLowPriorityShedWhenBudgetSpent();
        testHighPriorityAdmittedWhenBudgetSpent();
        testNullHeadersNeverCrash();
        System.out.println("All ApiGatewaySimulatorV3 tests passed!");
    }

    // --- v1/v2 parity -------------------------------------------------------

    private static void testNormalTrace() {
        ApiGatewaySimulatorV3 gateway = makeGateway(new CircuitBreaker());
        Response res = gateway.handleRequest(authedRequest(), null);
        assertCondition(res.statusCode == 200, "expected 200");
        assertCondition("OK from downstream".equals(res.body), "expected OK body");
    }

    private static void testMissingAuthorizationReturns401() {
        ApiGatewaySimulatorV3 gateway = makeGateway(new CircuitBreaker());
        Response res = gateway.handleRequest(new Request("/api/v1/data", new HashMap<>()), null);
        assertCondition(res.statusCode == 401, "expected 401");
    }

    private static void testOpenBreakerFastFails503() {
        CircuitBreaker breaker = new CircuitBreaker();
        breaker.tripOpen();
        ApiGatewaySimulatorV3 gateway = makeGateway(breaker);
        Response res = gateway.handleRequest(authedRequest(), null);
        assertCondition(res.statusCode == 503, "expected 503 from open breaker");
    }

    private static void testInternalHeadersScrubbedBeforeForwarding() {
        Map<String, String> seen = new HashMap<>();
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer valid-token");
        headers.put("X-Internal-Auth", "spoofed");
        ApiGatewaySimulatorV3 gateway = makeGateway(new CircuitBreaker());
        gateway.handleRequest(new Request("/api/v1/data", headers), null,
                (path, h) -> {
                    seen.putAll(h);
                    return new Response(200, "ok");
                });
        assertCondition(!seen.containsKey("X-Internal-Auth"), "internal header must be scrubbed");
        assertCondition(seen.containsKey("Authorization"), "auth header must survive");
    }

    private static void testRetryExhaustedReturns502() {
        ApiGatewaySimulatorV3 gateway = new ApiGatewaySimulatorV3(
                1, 500L, millis -> {}, new Random(7), new CircuitBreaker(),
                null, null, new HashMap<>(), 100, () -> 0L);
        Response res = gateway.handleRequest(authedRequest(), null,
                (path, h) -> {
                    throw new v2_extended.DownstreamError("down");
                });
        assertCondition(res.statusCode == 502, "expected 502 after retries exhausted");
    }

    // --- v3 item 1: tiered rate limiting ------------------------------------

    private static void testBatchCappedPerTier() {
        List<String> fetches = new ArrayList<>();
        Map<String, Integer> quota = new HashMap<>();
        quota.put("c1", 100);
        quota.put("c2", 100);
        Map<String, Integer> caps = new HashMap<>();
        caps.put("free", 5);
        caps.put("pro", 20);
        TieredRateLimiterV3 limiter = new TieredRateLimiterV3((clientId, maxTokens) -> {
            fetches.add(clientId + ":" + maxTokens);
            int remaining = quota.get(clientId);
            int dispensed = Math.min(remaining, maxTokens);
            quota.put(clientId, remaining - dispensed);
            return dispensed;
        }, caps);

        limiter.allow("c1", "free");
        limiter.allow("c2", "pro");

        assertCondition(fetches.size() == 2, "two fetches expected");
        assertCondition("c1:5".equals(fetches.get(0)), "free batch capped at 5, got " + fetches.get(0));
        assertCondition("c2:20".equals(fetches.get(1)), "pro batch capped at 20, got " + fetches.get(1));
        assertCondition(limiter.localRemaining("c1") == 4, "c1 should hold 4 locally");
        assertCondition(limiter.localRemaining("c2") == 19, "c2 should hold 19 locally");
    }

    private static void testLocalBatchServesWithoutCentralCalls() {
        int[] fetchCount = {0};
        Map<String, Integer> caps = new HashMap<>();
        caps.put("free", 5);
        TieredRateLimiterV3 limiter = new TieredRateLimiterV3((clientId, maxTokens) -> {
            fetchCount[0]++;
            return maxTokens;
        }, caps);

        for (int i = 0; i < 5; i++) {
            assertCondition(limiter.allow("c1", "free"), "request " + i + " should be allowed");
        }
        assertCondition(fetchCount[0] == 1, "one fetch for five requests, got " + fetchCount[0]);
    }

    private static void testExhaustedQuotaRejects() {
        int[] quota = {2};
        Map<String, Integer> caps = new HashMap<>();
        caps.put("free", 5);
        TieredRateLimiterV3 limiter = new TieredRateLimiterV3((clientId, maxTokens) -> {
            int dispensed = Math.min(quota[0], maxTokens);
            quota[0] -= dispensed;
            return dispensed;
        }, caps);

        assertCondition(limiter.allow("c1", "free"), "first allowed");
        assertCondition(limiter.allow("c1", "free"), "second allowed");
        assertCondition(!limiter.allow("c1", "free"), "third rejected: quota gone");
    }

    private static void testGateway429WhenQuotaGone() {
        int[] quota = {1};
        Map<String, Integer> caps = new HashMap<>();
        caps.put("free", 5);
        TieredRateLimiterV3 limiter = new TieredRateLimiterV3((clientId, maxTokens) -> {
            int dispensed = Math.min(quota[0], maxTokens);
            quota[0] -= dispensed;
            return dispensed;
        }, caps);
        ApiGatewaySimulatorV3 gateway = new ApiGatewaySimulatorV3(
                2, 500L, millis -> {}, new Random(7), new CircuitBreaker(),
                limiter, null, new HashMap<>(), 100, () -> 0L);

        Response first = gateway.handleRequest(authedRequest(), null);
        Response second = gateway.handleRequest(authedRequest(), null);
        assertCondition(first.statusCode == 200, "first request allowed, got " + first.statusCode);
        assertCondition(second.statusCode == 429, "second request limited, got " + second.statusCode);
    }

    // --- v3 item 2: bounded connection pool, route timeouts -----------------

    private static void testPoolReusesIdleConnections() {
        ConnectionPoolV3 pool = new ConnectionPoolV3(2);
        int first = pool.acquire();
        pool.release(first);
        assertCondition(pool.acquire() == first, "idle connection should be reused");
        assertCondition(pool.getCheckedOut() == 1, "one checked out");
    }

    private static void testPoolIsBounded() {
        ConnectionPoolV3 pool = new ConnectionPoolV3(2);
        pool.acquire();
        pool.acquire();
        boolean threw = false;
        try {
            pool.acquire();
        } catch (ConnectionPoolV3.PoolExhaustedException expected) {
            threw = true;
        }
        assertCondition(threw, "pool must refuse past its bound");
    }

    private static void testGateway503WhenPoolExhaustedThenRecovers() {
        ConnectionPoolV3 pool = new ConnectionPoolV3(1);
        int held = pool.acquire();
        ApiGatewaySimulatorV3 gateway = new ApiGatewaySimulatorV3(
                2, 500L, millis -> {}, new Random(7), new CircuitBreaker(),
                null, pool, new HashMap<>(), 100, () -> 0L);

        Response res = gateway.handleRequest(authedRequest(), null);
        assertCondition(res.statusCode == 503, "expected 503 with exhausted pool");

        pool.release(held);
        res = gateway.handleRequest(authedRequest(), null);
        assertCondition(res.statusCode == 200, "expected 200 after release");
        assertCondition(pool.getCheckedOut() == 0, "gateway must release its connection");
    }

    private static void testRouteTimeoutReturns504() {
        FakeClock clock = new FakeClock();
        Map<String, Long> timeouts = new HashMap<>();
        timeouts.put("/api/slow", 1000L);
        ApiGatewaySimulatorV3 gateway = new ApiGatewaySimulatorV3(
                2, 500L, millis -> {}, new Random(7), new CircuitBreaker(),
                null, null, timeouts, 100, clock);
        Response res = gateway.handleRequest(new Request("/api/slow", authedRequest().headers), null,
                (path, h) -> {
                    clock.advance(2000L);
                    return new Response(200, "slow but ok");
                });
        assertCondition(res.statusCode == 504, "expected 504 past route timeout, got " + res.statusCode);
        assertCondition("Gateway Timeout".equals(res.body), "expected Gateway Timeout body");
    }

    private static void testRouteWithinTimeoutPasses() {
        FakeClock clock = new FakeClock();
        Map<String, Long> timeouts = new HashMap<>();
        timeouts.put("/api/fast", 1000L);
        ApiGatewaySimulatorV3 gateway = new ApiGatewaySimulatorV3(
                2, 500L, millis -> {}, new Random(7), new CircuitBreaker(),
                null, null, timeouts, 100, clock);
        Response res = gateway.handleRequest(new Request("/api/fast", authedRequest().headers), null,
                (path, h) -> {
                    clock.advance(500L);
                    return new Response(200, "quick");
                });
        assertCondition(res.statusCode == 200, "expected 200 within timeout");
    }

    // --- v3 item 3: load shedding -------------------------------------------

    private static void testLowPriorityShedWhenBudgetSpent() {
        ApiGatewaySimulatorV3 gateway = new ApiGatewaySimulatorV3(
                2, 500L, millis -> {}, new Random(7), new CircuitBreaker(),
                null, null, new HashMap<>(), 1, () -> 0L);
        gateway.setInFlightForTest(1);
        Map<String, String> headers = authedRequest().headers;
        headers.put("x-priority", "low");
        Response res = gateway.handleRequest(new Request("/api/v1/data", headers), null);
        assertCondition(res.statusCode == 503, "low priority must shed at budget");
        assertCondition(res.body.contains("load shed"), "shed reason expected");
    }

    private static void testHighPriorityAdmittedWhenBudgetSpent() {
        ApiGatewaySimulatorV3 gateway = new ApiGatewaySimulatorV3(
                2, 500L, millis -> {}, new Random(7), new CircuitBreaker(),
                null, null, new HashMap<>(), 1, () -> 0L);
        gateway.setInFlightForTest(1);
        Map<String, String> headers = authedRequest().headers;
        headers.put("x-priority", "high");
        Response res = gateway.handleRequest(new Request("/api/v1/data", headers), null);
        assertCondition(res.statusCode == 200, "high priority must be admitted");
        assertCondition(gateway.getInFlight() == 1, "in-flight restored after the call");
    }

    private static void testNullHeadersNeverCrash() {
        ApiGatewaySimulatorV3 gateway = new ApiGatewaySimulatorV3(
                2, 500L, millis -> {}, new Random(7), new CircuitBreaker(),
                null, null, new HashMap<>(), 1, () -> 0L);
        gateway.setInFlightForTest(1);
        Response res = gateway.handleRequest(new Request("/api/v1/data", null), null);
        assertCondition(res.statusCode == 503, "null headers at budget should shed, not crash");

        gateway.setInFlightForTest(0);
        res = gateway.handleRequest(new Request("/api/v1/data", null), null);
        assertCondition(res.statusCode == 401, "null headers within budget should 401, not crash");
    }

    private static void assertCondition(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Test failed: " + message);
        }
    }
}

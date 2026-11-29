import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class ApiGatewayMiddlewareTest {

    private static Map<String, String> authHeaders(String token, String clientId) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", token);
        if (clientId != null) {
            headers.put("X-Client-Id", clientId);
        }
        return headers;
    }

    @Test
    public void testRequestPassesAllFiltersAndReachesBackend() {
        AtomicLong clock = new AtomicLong(1_000L);
        LoggingFilter logging = new LoggingFilter(clock::get);
        AuthenticationFilter auth = new AuthenticationFilter(
                new HashSet<>(Collections.singletonList("Bearer valid")));
        RateLimitingFilter rateLimit = new RateLimitingFilter(5, 1_000L, clock::get);
        CircuitBreakerFilter cb = new CircuitBreakerFilter(3, 5_000L, clock::get);
        AtomicInteger backendCalls = new AtomicInteger(0);

        ApiGateway gateway = new ApiGateway();
        gateway.addFilter(logging);
        gateway.addFilter(auth);
        gateway.addFilter(rateLimit);
        gateway.addFilter(cb);
        gateway.addRoute("/api/orders", ctx -> {
            backendCalls.incrementAndGet();
            ctx.getResponse().setStatusCode(200);
            ctx.getResponse().setBody("order-ok:" + ctx.getRequest().getPath());
        });

        ResponseContext res = gateway.handle(
                new RequestContext("GET", "/api/orders/101", authHeaders("Bearer valid", "c1")));

        assertEquals(200, res.getStatusCode());
        assertEquals("order-ok:/api/orders/101", res.getBody());
        assertEquals("4", res.getHeader("X-RateLimit-Remaining"));
        assertEquals(1, backendCalls.get());
        assertEquals(2, logging.getEntries().size());
    }

    @Test
    public void testPostProcessingRunsInReverseOrder() {
        List<String> trace = new ArrayList<>();

        Filter first = (ctx, chain) -> {
            trace.add("pre-1");
            chain.doFilter(ctx);
            trace.add("post-1");
        };
        Filter second = (ctx, chain) -> {
            trace.add("pre-2");
            chain.doFilter(ctx);
            trace.add("post-2");
        };
        Filter third = (ctx, chain) -> {
            trace.add("pre-3");
            chain.doFilter(ctx);
            trace.add("post-3");
        };

        ApiGateway gateway = new ApiGateway();
        gateway.addFilter(first);
        gateway.addFilter(second);
        gateway.addFilter(third);
        gateway.addRoute("/trace", ctx -> {
            trace.add("backend");
            ctx.getResponse().setStatusCode(200);
        });

        ResponseContext res = gateway.handle(new RequestContext("GET", "/trace", null));

        assertEquals(200, res.getStatusCode());
        assertEquals(
                Arrays.asList("pre-1", "pre-2", "pre-3", "backend", "post-3", "post-2", "post-1"),
                trace);
    }

    @Test
    public void testAuthenticationFailureShortCircuitsWith401AndNeverCallsBackend() {
        AtomicInteger backendCalls = new AtomicInteger(0);
        AuthenticationFilter auth = new AuthenticationFilter(
                new HashSet<>(Collections.singletonList("Bearer good-token")));

        ApiGateway gateway = new ApiGateway();
        gateway.addFilter(auth);
        gateway.addRoute("/api/private", ctx -> {
            backendCalls.incrementAndGet();
            ctx.getResponse().setStatusCode(200);
        });

        ResponseContext missing = gateway.handle(new RequestContext("GET", "/api/private", null));
        ResponseContext wrong = gateway.handle(
                new RequestContext("GET", "/api/private", authHeaders("Bearer bad-token", "c1")));

        assertEquals(401, missing.getStatusCode());
        assertTrue(missing.getBody().contains("Unauthorized"));
        assertEquals(401, wrong.getStatusCode());
        assertEquals(0, backendCalls.get());
    }

    @Test
    public void testRateLimitReturns429AndRecoversAfterWindowWithFakeClock() {
        AtomicLong clock = new AtomicLong(10_000L);
        AtomicInteger backendCalls = new AtomicInteger(0);
        RateLimitingFilter rateLimit = new RateLimitingFilter(2, 1_000L, clock::get);

        ApiGateway gateway = new ApiGateway();
        gateway.addFilter(rateLimit);
        gateway.addRoute("/api/items", ctx -> {
            backendCalls.incrementAndGet();
            ctx.getResponse().setStatusCode(200);
            ctx.getResponse().setBody("ok");
        });

        Map<String, String> headers = Collections.singletonMap("X-Client-Id", "alice");

        ResponseContext r1 = gateway.handle(new RequestContext("GET", "/api/items", headers));
        clock.addAndGet(200L);
        ResponseContext r2 = gateway.handle(new RequestContext("GET", "/api/items", headers));
        ResponseContext r3 = gateway.handle(new RequestContext("GET", "/api/items", headers));

        assertEquals(200, r1.getStatusCode());
        assertEquals(200, r2.getStatusCode());
        assertEquals(429, r3.getStatusCode());
        assertEquals("0", r3.getHeader("X-RateLimit-Remaining"));
        assertTrue(r3.getBody().contains("Too Many Requests"));
        assertEquals(2, backendCalls.get());

        // Advance clock past first request's window (10_000 + 1_000 = 11_000)
        clock.set(11_000L);
        ResponseContext r4 = gateway.handle(new RequestContext("GET", "/api/items", headers));
        assertEquals(200, r4.getStatusCode());
        assertEquals(3, backendCalls.get());
    }

    @Test
    public void testLoggingFilterRecordsRequestAndResponseWithLatency() {
        AtomicLong clock = new AtomicLong(5_000L);
        LoggingFilter logging = new LoggingFilter(clock::get);

        ApiGateway gateway = new ApiGateway();
        gateway.addFilter(logging);
        gateway.addRoute("/api/ping", ctx -> {
            clock.addAndGet(42L);
            ctx.getResponse().setStatusCode(201);
            ctx.getResponse().setBody("pong");
        });

        ResponseContext res = gateway.handle(new RequestContext("POST", "/api/ping", null));

        assertEquals(201, res.getStatusCode());
        List<String> entries = logging.getEntries();
        assertEquals(2, entries.size());
        assertEquals("REQUEST POST /api/ping", entries.get(0));
        assertEquals("RESPONSE POST /api/ping -> 201 (42ms)", entries.get(1));
    }

    @Test
    public void testUnmatchedPathReturns404() {
        ApiGateway gateway = new ApiGateway();
        gateway.addRoute("/api/orders", ctx -> ctx.getResponse().setStatusCode(200));

        ResponseContext res = gateway.handle(new RequestContext("GET", "/api/invoices", null));

        assertEquals(404, res.getStatusCode());
        assertEquals("application/json", res.getHeader("Content-Type"));
        assertTrue(res.getBody().contains("Not Found"));
        assertTrue(res.getBody().contains("/api/invoices"));
    }

    @Test
    public void testLongestPrefixRoutingAndSegmentBoundaryMatching() {
        ApiGateway gateway = new ApiGateway();
        gateway.addRoute("/api", ctx -> ctx.getResponse().setBody("generic-api"));
        gateway.addRoute("/api/users", ctx -> ctx.getResponse().setBody("users-service"));

        ResponseContext usersDetail = gateway.handle(new RequestContext("GET", "/api/users/42", null));
        ResponseContext userSingular = gateway.handle(new RequestContext("GET", "/api/user", null));

        assertEquals(200, usersDetail.getStatusCode());
        assertEquals("users-service", usersDetail.getBody());
        assertEquals(200, userSingular.getStatusCode());
        assertEquals("generic-api", userSingular.getBody());
    }

    @Test
    public void testBackendExceptionBecomesStructured500() {
        ApiGateway gateway = new ApiGateway();
        gateway.addRoute("/api/boom", ctx -> {
            throw new RuntimeException("DB connection lost");
        });

        ResponseContext res = gateway.handle(new RequestContext("GET", "/api/boom", null));

        assertEquals(500, res.getStatusCode());
        assertEquals("application/json", res.getHeader("Content-Type"));
        assertTrue(res.getBody().contains("Internal Server Error"));
        assertTrue(res.getBody().contains("DB connection lost"));
    }

    @Test
    public void testFilterExceptionBecomesStructured500() {
        Filter brokenFilter = (ctx, chain) -> {
            throw new IllegalStateException("Malformed header payload");
        };

        ApiGateway gateway = new ApiGateway();
        gateway.addFilter(brokenFilter);
        gateway.addRoute("/api/test", ctx -> ctx.getResponse().setStatusCode(200));

        ResponseContext res = gateway.handle(new RequestContext("GET", "/api/test", null));

        assertEquals(500, res.getStatusCode());
        assertEquals("application/json", res.getHeader("Content-Type"));
        assertTrue(res.getBody().contains("Internal Server Error"));
        assertTrue(res.getBody().contains("Malformed header payload"));
    }

    @Test
    public void testCircuitBreakerOpensAfterNBackendFailuresAndReturns503() {
        AtomicLong clock = new AtomicLong(1_000L);
        AtomicInteger backendCalls = new AtomicInteger(0);
        CircuitBreakerFilter cb = new CircuitBreakerFilter(3, 10_000L, clock::get);

        ApiGateway gateway = new ApiGateway();
        gateway.addFilter(cb);
        gateway.addRoute("/api/flaky", ctx -> {
            backendCalls.incrementAndGet();
            ctx.getResponse().setStatusCode(502);
            ctx.getResponse().setBody("Bad Gateway");
        });

        assertEquals(502, gateway.handle(new RequestContext("GET", "/api/flaky", null)).getStatusCode());
        assertEquals(502, gateway.handle(new RequestContext("GET", "/api/flaky", null)).getStatusCode());
        assertEquals(CircuitBreakerFilter.State.CLOSED, cb.getState());
        assertEquals(502, gateway.handle(new RequestContext("GET", "/api/flaky", null)).getStatusCode());
        assertEquals(CircuitBreakerFilter.State.OPEN, cb.getState());

        ResponseContext shortCircuited = gateway.handle(new RequestContext("GET", "/api/flaky", null));
        assertEquals(503, shortCircuited.getStatusCode());
        assertTrue(shortCircuited.getBody().contains("Circuit breaker is OPEN"));
        assertEquals(3, backendCalls.get());
    }

    @Test
    public void testCircuitBreakerRecoversAfterOpenDurationViaHalfOpen() {
        AtomicLong clock = new AtomicLong(1_000L);
        AtomicInteger failRemaining = new AtomicInteger(2);
        CircuitBreakerFilter cb = new CircuitBreakerFilter(2, 5_000L, clock::get);

        ApiGateway gateway = new ApiGateway();
        gateway.addFilter(cb);
        gateway.addRoute("/api/recover", ctx -> {
            if (failRemaining.getAndDecrement() > 0) {
                throw new RuntimeException("Upstream down");
            }
            ctx.getResponse().setStatusCode(200);
            ctx.getResponse().setBody("recovered");
        });

        assertEquals(500, gateway.handle(new RequestContext("GET", "/api/recover", null)).getStatusCode());
        assertEquals(500, gateway.handle(new RequestContext("GET", "/api/recover", null)).getStatusCode());
        assertEquals(CircuitBreakerFilter.State.OPEN, cb.getState());
        assertEquals(503, gateway.handle(new RequestContext("GET", "/api/recover", null)).getStatusCode());

        clock.addAndGet(5_000L);
        ResponseContext probe = gateway.handle(new RequestContext("GET", "/api/recover", null));
        assertEquals(200, probe.getStatusCode());
        assertEquals("recovered", probe.getBody());
        assertEquals(CircuitBreakerFilter.State.CLOSED, cb.getState());
    }

    @Test
    public void testAddingCustomFilterRequiresNoChangeToFilterChain() {
        Filter correlationIdFilter = (ctx, chain) -> {
            ctx.getRequest().setHeader("X-Correlation-Id", "corr-99");
            chain.doFilter(ctx);
            ctx.getResponse().setHeader("X-Correlation-Id", ctx.getRequest().getHeader("X-Correlation-Id"));
        };

        ApiGateway gateway = new ApiGateway();
        gateway.addFilter(correlationIdFilter);
        gateway.addRoute("/api/echo", ctx -> {
            ctx.getResponse().setStatusCode(200);
            ctx.getResponse().setBody("seen:" + ctx.getRequest().getHeader("X-Correlation-Id"));
        });

        ResponseContext res = gateway.handle(new RequestContext("GET", "/api/echo", null));

        assertEquals(200, res.getStatusCode());
        assertEquals("seen:corr-99", res.getBody());
        assertEquals("corr-99", res.getHeader("X-Correlation-Id"));
    }

    @Test
    public void testConcurrentRequestsFromEightThreads() throws Exception {
        AtomicLong clock = new AtomicLong(1_000L);
        LoggingFilter logging = new LoggingFilter(clock::get);
        AuthenticationFilter auth = new AuthenticationFilter(
                new HashSet<>(Collections.singletonList("Bearer team-token")));
        RateLimitingFilter rateLimit = new RateLimitingFilter(5, 1_000L, clock::get);
        CircuitBreakerFilter cb = new CircuitBreakerFilter(10, 5_000L, clock::get);
        AtomicInteger backendCalls = new AtomicInteger(0);

        ApiGateway gateway = new ApiGateway();
        gateway.addFilter(logging);
        gateway.addFilter(auth);
        gateway.addFilter(rateLimit);
        gateway.addFilter(cb);
        gateway.addRoute("/api/work", ctx -> {
            backendCalls.incrementAndGet();
            ctx.getResponse().setStatusCode(200);
            ctx.getResponse().setBody("done:" + ctx.getRequest().getHeader("X-Client-Id"));
        });

        int threadCount = 8;
        int requestsPerThread = 4;
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startGate = new CountDownLatch(1);
        List<Future<List<Integer>>> futures = new ArrayList<>();

        for (int t = 0; t < threadCount; t++) {
            final String clientId = "client-" + t;
            futures.add(pool.submit(() -> {
                startGate.await(5, TimeUnit.SECONDS);
                List<Integer> codes = new ArrayList<>();
                for (int r = 0; r < requestsPerThread; r++) {
                    ResponseContext res = gateway.handle(
                            new RequestContext("GET", "/api/work/" + r, authHeaders("Bearer team-token", clientId)));
                    codes.add(res.getStatusCode());
                }
                return codes;
            }));
        }

        startGate.countDown();
        int totalOk = 0;
        for (Future<List<Integer>> future : futures) {
            List<Integer> codes = future.get(5, TimeUnit.SECONDS);
            for (int code : codes) {
                assertEquals(200, code);
                totalOk++;
            }
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));

        int expectedTotal = threadCount * requestsPerThread;
        assertEquals(expectedTotal, totalOk);
        assertEquals(expectedTotal, backendCalls.get());
        assertEquals(expectedTotal * 2, logging.getEntries().size());
    }
}

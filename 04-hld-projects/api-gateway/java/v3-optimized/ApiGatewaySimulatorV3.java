package v3_optimized;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import v2_extended.ApiGatewaySimulator;
import v2_extended.CircuitBreaker;
import v2_extended.Downstream;
import v2_extended.DownstreamError;
import v2_extended.Request;
import v2_extended.Response;
import v2_extended.Sleeper;
import v2_extended.TimeSource;

/**
 * v3-optimized API gateway simulator, extending the merged v2 pipeline
 * (header scrubbing, jittered bounded retries, half-open rolling-rate
 * circuit breaker) with:
 *
 * 1. Tiered local rate limiting with capped pre-fetch batches (PITFALLS).
 * 2. A bounded upstream connection pool with per-route timeouts that
 *    return 504 on expiry (PITFALLS).
 * 3. Priority load shedding under a bounded in-flight budget: once the
 *    budget is spent, low-priority traffic sheds with 503 while
 *    high-priority traffic is admitted (PITFALLS).
 */
public class ApiGatewaySimulatorV3 {

    private final CircuitBreaker circuitBreaker;
    private final int maxRetries;
    private final long backoffBaseMillis;
    private final Sleeper sleeper;
    private final Random rng;
    private final TieredRateLimiterV3 rateLimiter;
    private final ConnectionPoolV3 pool;
    private final Map<String, Long> routeTimeoutsMillis;
    private final int maxInFlight;
    private final TimeSource clock;
    private int inFlight = 0;

    public ApiGatewaySimulatorV3(
            int maxRetries,
            long backoffBaseMillis,
            Sleeper sleeper,
            Random rng,
            CircuitBreaker circuitBreaker,
            TieredRateLimiterV3 rateLimiter,
            ConnectionPoolV3 pool,
            Map<String, Long> routeTimeoutsMillis,
            int maxInFlight,
            TimeSource clock) {
        if (maxInFlight < 1) {
            throw new IllegalArgumentException("maxInFlight must be >= 1");
        }
        this.circuitBreaker = circuitBreaker;
        this.maxRetries = maxRetries;
        this.backoffBaseMillis = backoffBaseMillis;
        this.sleeper = sleeper;
        this.rng = rng;
        this.rateLimiter = rateLimiter;
        this.pool = pool;
        this.routeTimeoutsMillis = new HashMap<>(routeTimeoutsMillis);
        this.maxInFlight = maxInFlight;
        this.clock = clock;
    }

    public int getInFlight() {
        return inFlight;
    }

    /** Test hook: simulate concurrent load without threads. */
    public void setInFlightForTest(int value) {
        this.inFlight = value;
    }

    public Response handleRequest(Request request, String clientTier) {
        return handle(request, clientTier,
                (path, headers) -> new Response(200, "OK from downstream"));
    }

    public Response handleRequest(Request request, String clientTier, Downstream downstream) {
        return handle(request, clientTier, downstream);
    }

    private Response handle(Request request, String clientTier, Downstream downstream) {
        // 3. Load shedding (v3 item 3): shed low-priority traffic once the
        // bounded in-flight budget is spent.
        String priority = request.headers == null
                ? "low"
                : request.headers.getOrDefault("x-priority", "low");
        if (inFlight >= maxInFlight && !"high".equals(priority)) {
            return new Response(503, "Service Unavailable: load shed");
        }

        inFlight++;
        try {
            // 1. Auth filter (unchanged from v1/v2).
            if (request.headers == null || !request.headers.containsKey("Authorization")) {
                return new Response(401, "Unauthorized");
            }

            // Rate limiting (v3 item 1), after auth, before downstream work.
            if (rateLimiter != null) {
                String clientId = request.headers.getOrDefault("x-client-id", "anonymous");
                String tier = clientTier != null ? clientTier : "free";
                if (!rateLimiter.allow(clientId, tier)) {
                    return new Response(429, "Too Many Requests");
                }
            }

            // 2. Circuit breaker filter (v2 rolling-rate breaker).
            if (!circuitBreaker.allowRequest()) {
                return new Response(503, "Service Unavailable");
            }

            Map<String, String> scrubbed = ApiGatewaySimulator.scrubHeaders(request.headers);
            Long timeout = routeTimeoutsMillis.get(request.path);

            Integer connection = null;
            if (pool != null) {
                try {
                    connection = pool.acquire();
                } catch (ConnectionPoolV3.PoolExhaustedException exhausted) {
                    return new Response(503, "Service Unavailable: no downstream connection");
                }
            }

            try {
                return callWithRetries(request.path, scrubbed, downstream, timeout);
            } finally {
                if (connection != null) {
                    pool.release(connection);
                }
            }
        } finally {
            inFlight--;
        }
    }

    private Response callWithRetries(String path, Map<String, String> scrubbed,
                                     Downstream downstream, Long timeoutMillis) {
        int attempt = 0;
        while (true) {
            long started = clock.nowMillis();
            try {
                Response response = downstream.call(path, scrubbed);
                if (response.statusCode >= 500) {
                    throw new DownstreamError("downstream returned " + response.statusCode);
                }
                if (timeoutMillis != null && clock.nowMillis() - started > timeoutMillis) {
                    circuitBreaker.recordFailure();
                    return new Response(504, "Gateway Timeout");
                }
                circuitBreaker.recordSuccess();
                return response;
            } catch (DownstreamError error) {
                if (attempt >= maxRetries) {
                    circuitBreaker.recordFailure();
                    return new Response(502, "Bad Gateway");
                }
                long baseDelay = backoffBaseMillis * (1L << attempt);
                try {
                    sleeper.sleep(baseDelay + (long) (rng.nextDouble() * baseDelay));
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    circuitBreaker.recordFailure();
                    return new Response(502, "Bad Gateway");
                }
                attempt++;
            }
        }
    }
}

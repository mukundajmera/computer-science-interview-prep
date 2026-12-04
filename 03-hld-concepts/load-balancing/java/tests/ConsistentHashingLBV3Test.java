package tests;

import java.util.HashMap;
import java.util.Map;
import v3_production.ConsistentHashingLB;

/**
 * Tests for the v3-production ConsistentHashingLB. Plain main() style with
 * explicit AssertionError checks, matching this unit's LoadBalancerTest.
 */
public final class ConsistentHashingLBV3Test {

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static ConsistentHashingLB makeLb() {
        ConsistentHashingLB.HealthCheckConfig config =
                new ConsistentHashingLB.HealthCheckConfig();
        config.intervalMs = 3600000; // background loop effectively disabled
        ConsistentHashingLB lb = new ConsistentHashingLB(100, config);
        lb.addServer("server-a", 1);
        lb.addServer("server-b", 1);
        lb.addServer("server-c", 1);
        return lb;
    }

    public static void main(String[] args) {
        stickyRoutingIsDeterministic();
        wraparoundRoutesToFirstRingEntry();
        failoverPastUnhealthyServer();
        removalMovesOnlyVictimKeys();
        failureThresholdMarksUnhealthyAndMetricsCount();
        connectionEndedFreesLeastConnectionsPick();
        roundRobinAndLeastConnections();
        System.out.println("ConsistentHashingLBV3Test passed");
    }

    private static void wraparoundRoutesToFirstRingEntry() {
        ConsistentHashingLB lb = makeLb();
        try {
            // "probe-261" hashes past the highest vnode hash in this 3x100
            // config, so routing wraps to the first ring entry (server-a,
            // verified against the live ring). Pins the ceilingEntry == null
            // fallback in getServerForKey.
            check("server-a".equals(lb.getServerForKey("probe-261")),
                    "probe-261 should wrap to server-a");
        } finally {
            lb.shutdown();
        }
    }

    private static void connectionEndedFreesLeastConnectionsPick() {
        ConsistentHashingLB lb = makeLb();
        try {
            lb.setAlgorithm(ConsistentHashingLB.Algorithm.LEAST_CONNECTIONS);
            lb.connectionStarted("server-a");
            lb.connectionStarted("server-b");
            lb.connectionStarted("server-c");
            lb.connectionEnded("server-c");
            // server-c is the unique minimum (0 vs 1, 1), so the pick is
            // order-independent; a no-op connectionEnded leaves a tie.
            check("server-c".equals(lb.getServer()),
                    "after ending c's connection, c should be the least-loaded pick");
        } finally {
            lb.shutdown();
        }
    }

    private static void stickyRoutingIsDeterministic() {
        ConsistentHashingLB lb = makeLb();
        try {
            String first = lb.getServerForKey("user-123");
            check("server-b".equals(first),
                    "user-123 should route to server-b, got " + first);
            check(first.equals(lb.getServerForKey("user-123")), "routing should be consistent");
            ConsistentHashingLB other = makeLb();
            try {
                check(first.equals(other.getServerForKey("user-123")),
                        "a fresh balancer should agree (md5, no salt)");
            } finally {
                other.shutdown();
            }
        } finally {
            lb.shutdown();
        }
    }

    private static void failoverPastUnhealthyServer() {
        ConsistentHashingLB lb = makeLb();
        try {
            String sticky = lb.getServerForKey("user-123");
            lb.recordFailure(sticky);
            lb.recordFailure(sticky);
            lb.recordFailure(sticky); // threshold 3: marked unhealthy
            String rerouted = lb.getServerForKey("user-123");
            check(rerouted != null && !rerouted.equals(sticky),
                    "routing should fail over to a healthy server, got " + rerouted);
            check(rerouted.equals(lb.getServerForKey("user-123")), "failover should be stable");
            // All unhealthy: no server at all.
            for (String s : new String[]{"server-a", "server-b", "server-c"}) {
                lb.recordFailure(s);
                lb.recordFailure(s);
                lb.recordFailure(s);
            }
            check(lb.getServerForKey("user-123") == null, "all unhealthy should return null");
        } finally {
            lb.shutdown();
        }
    }

    private static void removalMovesOnlyVictimKeys() {
        ConsistentHashingLB lb = makeLb();
        try {
            String[] keys = new String[100];
            Map<String, String> before = new HashMap<>();
            int victims = 0;
            for (int i = 0; i < keys.length; i++) {
                keys[i] = "key-" + i;
                String server = lb.getServerForKey(keys[i]);
                before.put(keys[i], server);
                if ("server-b".equals(server)) {
                    victims++;
                }
            }
            lb.removeServer("server-b");
            for (String key : keys) {
                String now = lb.getServerForKey(key);
                check(!"server-b".equals(now), "removed server should get no keys");
                if (!"server-b".equals(before.get(key))) {
                    check(before.get(key).equals(now),
                            "non-victim key should keep its server: " + key);
                }
            }
            check(victims > 0 && victims < keys.length,
                    "victims should be a proper subset, got " + victims);
        } finally {
            lb.shutdown();
        }
    }

    private static void failureThresholdMarksUnhealthyAndMetricsCount() {
        ConsistentHashingLB lb = makeLb();
        try {
            lb.recordFailure("server-a");
            lb.recordFailure("server-a");
            check(lb.getHealthyServerCount() == 3, "two failures are below threshold 3");
            lb.recordFailure("server-a");
            check(lb.getHealthyServerCount() == 2, "third failure should mark server-a unhealthy");
            lb.recordSuccess("server-b", 12);
            ConsistentHashingLB.Metrics metrics = lb.getMetrics();
            check(metrics.getTotalRequests() == 4, "metrics should count 4 requests");
            check(metrics.getFailedRequests() == 3, "metrics should count 3 failures");
            check(Math.abs(metrics.getSuccessRate() - 25.0) < 0.001,
                    "success rate should be 25%, got " + metrics.getSuccessRate());
        } finally {
            lb.shutdown();
        }
    }

    private static void roundRobinAndLeastConnections() {
        ConsistentHashingLB lb = makeLb();
        try {
            lb.setAlgorithm(ConsistentHashingLB.Algorithm.ROUND_ROBIN);
            // serverNodes is a ConcurrentHashMap, so the rotation order is
            // hash-based; pin the rotation properties instead: one full cycle
            // visits each server once and then repeats the same order.
            String[] cycle = {lb.getServer(), lb.getServer(), lb.getServer()};
            check(!cycle[0].equals(cycle[1]) && !cycle[1].equals(cycle[2])
                    && !cycle[0].equals(cycle[2]),
                    "one cycle should visit three distinct servers");
            for (int i = 0; i < 3; i++) {
                check(cycle[i].equals(lb.getServer()),
                        "cycle " + i + " should repeat the same order");
            }
            lb.setAlgorithm(ConsistentHashingLB.Algorithm.LEAST_CONNECTIONS);
            lb.connectionStarted("server-a");
            String idle = lb.getServer();
            check(!"server-a".equals(idle), "least connections should skip loaded a");
            String other = "server-b".equals(idle) ? "server-c" : "server-b";
            lb.connectionStarted(other);
            check(idle.equals(lb.getServer()),
                    "with a and " + other + " loaded, the idle server should be picked");
            lb.connectionEnded("server-a");
            String released = lb.getServer();
            check("server-a".equals(released) || idle.equals(released),
                    "after release, pick should be a or the idle server, got " + released);
        } finally {
            lb.shutdown();
        }
    }
}

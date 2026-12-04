package tests;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import v2_realistic.WeightedLoadBalancer;

/**
 * Tests for the v2-realistic WeightedLoadBalancer. Plain main() style with
 * explicit AssertionError checks, matching this unit's LoadBalancerTest.
 * Uses the public API only; the consecutive-failure thresholds are pinned in
 * the python tests (the java health-check pass is private).
 */
public final class WeightedLoadBalancerV2Test {

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static WeightedLoadBalancer makeLb() {
        List<WeightedLoadBalancer.Server> servers = new ArrayList<>(Arrays.asList(
                new WeightedLoadBalancer.Server("a", 2),
                new WeightedLoadBalancer.Server("b", 1)));
        WeightedLoadBalancer.HealthCheckConfig config =
                new WeightedLoadBalancer.HealthCheckConfig();
        config.intervalSeconds = 10000; // background loop effectively disabled
        return new WeightedLoadBalancer(servers, config);
    }

    public static void main(String[] args) {
        weightExpandedRotationOrder();
        manualUnhealthyMarkRemovesServerFromRotation();
        noHealthyServersReturnsNull();
        System.out.println("WeightedLoadBalancerV2Test passed");
    }

    private static void weightExpandedRotationOrder() {
        WeightedLoadBalancer lb = makeLb();
        try {
            // Weight 2 expands "a" to two slots: the cycle is a, a, b.
            String[] expected = {"a", "a", "b", "a", "a", "b", "a"};
            for (int i = 0; i < expected.length; i++) {
                String got = lb.getNextServer();
                check(expected[i].equals(got),
                        "position " + i + " should be " + expected[i] + ", got " + got);
            }
            Map<String, Long> dist = lb.getRequestDistribution();
            check(dist.get("a") == 5L && dist.get("b") == 2L,
                    "distribution should be a=5 b=2, got " + dist);
        } finally {
            lb.shutdown();
        }
    }

    private static void manualUnhealthyMarkRemovesServerFromRotation() {
        WeightedLoadBalancer lb = makeLb();
        try {
            lb.markServerUnhealthy("b");
            check(lb.getHealthyServerCount() == 1, "only a should stay healthy");
            for (int i = 0; i < 3; i++) {
                check("a".equals(lb.getNextServer()), "b should get no traffic once unhealthy");
            }
        } finally {
            lb.shutdown();
        }
    }

    private static void noHealthyServersReturnsNull() {
        WeightedLoadBalancer lb = makeLb();
        try {
            lb.markServerUnhealthy("a");
            lb.markServerUnhealthy("b");
            check(lb.getNextServer() == null, "no healthy servers should return null");
            check(lb.getHealthyServerCount() == 0, "healthy count should be 0");
        } finally {
            lb.shutdown();
        }
    }
}

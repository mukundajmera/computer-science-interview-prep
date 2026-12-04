import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * Tests for the v3-distributed GeographicLoadBalancer, RegionHealth, RequestRouter
 * and HealthCheckService (GlobalLoadBalancer.java). Compile against the v3-distributed
 * folder. The existing multi-version UrlShortenerTest.java is left as is.
 */
class GlobalLoadBalancerV3Test {

    /** Test-only regional service that only knows its region name. */
    static class NamedRegion implements RegionalService {
        final String region;

        NamedRegion(String region) {
            this.region = region;
        }

        @Override
        public CreateUrlResponse createUrl(CreateUrlRequest request, String baseUrl) {
            return null;
        }

        @Override
        public Optional<String> getUrl(String shortCode) {
            return Optional.empty();
        }

        @Override
        public Optional<UrlStats> getStats(String shortCode) {
            return Optional.empty();
        }

        @Override
        public boolean deleteUrl(String shortCode) {
            return false;
        }

        @Override
        public void replicate(String shortCode, String longUrl) {
        }

        @Override
        public String getRegion() {
            return region;
        }
    }

    private static Set<String> set(String... names) {
        return new HashSet<>(Arrays.asList(names));
    }

    private static GeographicLoadBalancer balancer() {
        Map<String, List<String>> prefs = new HashMap<>();
        prefs.put("EU", Arrays.asList("eu", "us"));
        prefs.put("IN", Arrays.asList("ap"));
        return new GeographicLoadBalancer(prefs, set("us", "eu", "ap"));
    }

    @Test
    void testBestRegionFollowsPreferenceOrderAmongHealthyRegions() {
        GeographicLoadBalancer lb = balancer();

        assertEquals("eu", lb.getBestRegion("EU"));
        assertEquals("ap", lb.getBestRegion("IN"));

        lb.markUnhealthy("eu");
        assertEquals("us", lb.getBestRegion("EU"));
    }

    @Test
    void testBestRegionFallsBackToAnyHealthyRegionThenToFirstPreference() {
        GeographicLoadBalancer lb = balancer();
        lb.markUnhealthy("eu");
        lb.markUnhealthy("us");

        // preferred regions are down, so the only healthy region (ap) is used
        assertEquals("ap", lb.getBestRegion("EU"));
        // unknown location: any healthy region
        assertEquals("ap", lb.getBestRegion("MARS"));

        lb.markUnhealthy("ap");
        // nothing healthy: first preference if the location has one, even though it is down
        assertEquals("eu", lb.getBestRegion("EU"));
        assertEquals("ap", lb.getBestRegion("IN"));
    }

    @Test
    void testBestRegionWithNoHealthyRegionAndNoPreferencePicksAnExistingRegion() {
        GeographicLoadBalancer lb = new GeographicLoadBalancer(new HashMap<String, List<String>>(), set("solo"));
        assertEquals("solo", lb.getBestRegion("anywhere"));
        lb.markUnhealthy("solo");
        assertEquals("solo", lb.getBestRegion("anywhere"));
    }

    @Test
    void testPreferencesNamingUnknownRegionsAreSkipped() {
        Map<String, List<String>> prefs = new HashMap<>();
        prefs.put("X", Arrays.asList("ghost", "us"));
        GeographicLoadBalancer lb = new GeographicLoadBalancer(prefs, set("us"));

        assertEquals("us", lb.getBestRegion("X"));
    }

    @Test
    void testHealthyRegionsTrackMarkUnhealthyAndMarkHealthy() {
        GeographicLoadBalancer lb = balancer();
        assertEquals(set("us", "eu", "ap"), lb.getHealthyRegions());

        lb.markUnhealthy("eu");
        assertEquals(set("us", "ap"), lb.getHealthyRegions());
        lb.markHealthy("eu");
        assertEquals(set("us", "eu", "ap"), lb.getHealthyRegions());

        // unknown regions are ignored
        lb.markUnhealthy("ghost");
        lb.markHealthy("ghost");
        lb.updateHealth("ghost", 5, false);
        assertEquals(3, lb.getHealthyRegions().size());
    }

    @Test
    void testRegionHealthStatusFollowsConsecutiveFailures() {
        RegionHealth h = new RegionHealth("us");
        assertEquals(RegionStatus.HEALTHY, h.getStatus());
        assertTrue(h.isHealthy());

        h.recordFailure();
        assertEquals(RegionStatus.DEGRADED, h.getStatus());
        assertFalse(h.isHealthy());
        h.recordFailure();
        assertEquals(RegionStatus.DEGRADED, h.getStatus());
        h.recordFailure();
        assertEquals(RegionStatus.UNHEALTHY, h.getStatus());

        h.recordSuccess(12.5);
        assertEquals(RegionStatus.HEALTHY, h.getStatus());
        assertEquals(12.5, h.getLatencyMs(), 0.0);
        h.recordFailure();
        assertEquals(RegionStatus.DEGRADED, h.getStatus());
        assertEquals("us", h.getRegion());
        assertTrue(h.getLastHealthCheck() > 0);
    }

    @Test
    void testSuccessResetsTheConsecutiveFailureCount() {
        RegionHealth h = new RegionHealth("us");

        h.recordFailure();
        h.recordFailure();
        h.recordSuccess(1.0);
        h.recordFailure();

        // fail, fail, success, fail: the counter restarted, so one failure only degrades
        assertEquals(RegionStatus.DEGRADED, h.getStatus());
        h.recordFailure();
        h.recordFailure();
        assertEquals(RegionStatus.UNHEALTHY, h.getStatus());
    }

    @Test
    void testUpdateHealthRecordsLatencyOrFailure() {
        GeographicLoadBalancer lb = balancer();

        lb.updateHealth("us", 42.0, true);
        assertEquals(42.0, lb.getRegionHealth().get("us").getLatencyMs(), 0.0);
        lb.updateHealth("us", 1.0, false);
        assertEquals(RegionStatus.DEGRADED, lb.getRegionHealth().get("us").getStatus());
        assertFalse(lb.getHealthyRegions().contains("us"));

        // markHealthy resets with latency 0
        lb.markHealthy("us");
        assertEquals(0.0, lb.getRegionHealth().get("us").getLatencyMs(), 0.0);
        // the returned map is a copy
        lb.getRegionHealth().clear();
        assertEquals(3, lb.getRegionHealth().size());
    }

    @Test
    void testRequestRouterRoutesToBestRegionAndListsHealthyServices() {
        GeographicLoadBalancer lb = balancer();
        Map<String, RegionalService> services = new LinkedHashMap<>();
        services.put("us", new NamedRegion("us"));
        services.put("eu", new NamedRegion("eu"));
        RequestRouter router = new RequestRouter(lb, services);

        assertEquals("eu", router.route("EU").getRegion());
        lb.markUnhealthy("eu");
        assertEquals("us", router.route("EU").getRegion());
        // "ap" is the best region for IN but has no service object
        assertNull(router.route("IN"));

        List<String> healthy = new ArrayList<>();
        for (RegionalService s : router.getAllHealthy()) {
            healthy.add(s.getRegion());
        }
        // ap is healthy but has no service, eu is unhealthy
        assertEquals(Arrays.asList("us"), healthy);
    }

    @Test
    void testHealthCheckServiceMarksRegionsHealthyAndStops() throws Exception {
        GeographicLoadBalancer lb = balancer();
        lb.markUnhealthy("us");
        lb.markUnhealthy("us");
        lb.markUnhealthy("us");
        assertFalse(lb.getHealthyRegions().contains("us"));

        Map<String, String> endpoints = new HashMap<>();
        endpoints.put("us", "http://us/health");
        HealthCheckService service = new HealthCheckService(lb, endpoints, 5);
        Thread t = new Thread(service);
        t.start();
        long deadline = System.currentTimeMillis() + 3000;
        while (!lb.getHealthyRegions().contains("us") && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        service.stop();
        t.join(2000);

        // current behavior: the built-in check always reports healthy
        assertTrue(lb.getHealthyRegions().contains("us"));
        assertFalse(t.isAlive());
    }

    @Test
    void testHealthCheckServiceMarksARegionUnhealthyWhenItsCheckThrows() throws Exception {
        // test-only balancer whose health update throws for one region
        GeographicLoadBalancer lb = new GeographicLoadBalancer(new HashMap<String, List<String>>(),
                set("us", "eu")) {
            @Override
            public void updateHealth(String region, double latencyMs, boolean success) {
                if (region.equals("us")) {
                    throw new IllegalStateException("probe failed");
                }
                super.updateHealth(region, latencyMs, success);
            }
        };
        Map<String, String> endpoints = new HashMap<>();
        endpoints.put("us", "http://us/health");
        endpoints.put("eu", "http://eu/health");
        HealthCheckService service = new HealthCheckService(lb, endpoints, 5);
        Thread t = new Thread(service);
        t.start();
        long deadline = System.currentTimeMillis() + 3000;
        while (lb.getHealthyRegions().contains("us") && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        service.stop();
        t.join(2000);

        assertFalse(lb.getHealthyRegions().contains("us"));
        assertTrue(lb.getHealthyRegions().contains("eu"));
        assertFalse(t.isAlive());
    }

    /** Cheap shape pin for GlobalLoadBalancer: plain interface with exactly these operations. */
    @Test
    void testGlobalLoadBalancerInterfaceShape() {
        TreeSet<String> names = new TreeSet<>();
        for (Method m : GlobalLoadBalancer.class.getDeclaredMethods()) {
            names.add(m.getName());
            assertFalse(m.isDefault());
        }
        assertTrue(GlobalLoadBalancer.class.isInterface());
        assertEquals(0, GlobalLoadBalancer.class.getTypeParameters().length);
        assertEquals(0, GlobalLoadBalancer.class.getDeclaredFields().length);
        assertEquals(new TreeSet<>(Arrays.asList("getBestRegion", "getHealthyRegions", "markHealthy", "markUnhealthy")), names);
        assertEquals(3, RegionStatus.values().length);
        assertEquals(RegionStatus.HEALTHY, RegionStatus.values()[0]);
    }
}

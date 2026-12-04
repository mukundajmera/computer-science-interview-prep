import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.TreeSet;

/**
 * Tests for the v3-distributed DistributedTicketingService
 * (DistributedTicketingService.java) with in-test fakes for the router,
 * orchestrator and event repository. Compile against the v3-distributed
 * folder. The existing multi-version TicketingPlatformTest.java is left as is.
 */
class DistributedTicketingServiceV3Test {

    static class FakeRouter implements DistributedTicketingService.RegionRouter {
        final List<String> readCalls = new ArrayList<>();
        final List<String> writeCalls = new ArrayList<>();
        final Map<String, String> writeRegions = new HashMap<>();

        @Override
        public String routeReadRegion(String userRegion, String eventId) {
            readCalls.add(userRegion + "|" + eventId);
            return "read-for-" + userRegion;
        }

        @Override
        public String routeWriteRegion(String eventId) {
            writeCalls.add(eventId);
            return writeRegions.getOrDefault(eventId, "us-east-1");
        }
    }

    static class FakeOrchestrator implements DistributedTicketingService.BookingOrchestrator {
        final List<List<String>> creates = new ArrayList<>();

        @Override
        public String createBooking(String region, String eventId, String holdId, String paymentToken, String idempotencyKey) {
            creates.add(Arrays.asList(region, eventId, holdId, paymentToken, idempotencyKey));
            return "booking-" + creates.size();
        }

        @Override
        public void reconcile(String bookingId) {
        }
    }

    static class FakeRepo implements DistributedTicketingService.GlobalEventRepository {
        final List<String> searches = new ArrayList<>();
        List<Map<String, String>> result = new ArrayList<>();

        @Override
        public List<Map<String, String>> search(String region, String city, int page, int pageSize) {
            searches.add(region + "|" + city + "|" + page + "|" + pageSize);
            return result;
        }
    }

    private static DistributedTicketingService service(FakeRouter router, FakeOrchestrator orchestrator, FakeRepo repo) {
        return new DistributedTicketingService(router, orchestrator, repo);
    }

    @Test
    void testSearchRoutesReadRegionWithWildcardEventAndPassesQueryThrough() {
        FakeRouter router = new FakeRouter();
        FakeRepo repo = new FakeRepo();
        repo.result = Collections.singletonList(Collections.singletonMap("id", "evt1"));

        List<Map<String, String>> found = service(router, new FakeOrchestrator(), repo)
            .searchEventsGlobal("eu", "Berlin", 2, 25);

        assertSame(repo.result, found);
        assertEquals(Arrays.asList("eu|*"), router.readCalls);
        assertEquals(Arrays.asList("read-for-eu|Berlin|2|25"), repo.searches);
        assertTrue(router.writeCalls.isEmpty());
    }

    @Test
    void testSearchReturnsEmptyListWhenRepositoryHasNoMatches() {
        FakeRepo repo = new FakeRepo();

        assertTrue(service(new FakeRouter(), new FakeOrchestrator(), repo)
            .searchEventsGlobal("ap", "Nowhere", 0, 10).isEmpty());
        assertEquals(1, repo.searches.size());
    }

    @Test
    void testCreateBookingRoutesToWriteRegionAndKeepsArgumentOrder() {
        FakeRouter router = new FakeRouter();
        router.writeRegions.put("evt9", "ap-northeast-1");
        FakeOrchestrator orchestrator = new FakeOrchestrator();

        String id = service(router, orchestrator, new FakeRepo())
            .createBookingGlobal("evt9", "hold-1", "tok-1", "idem-1");

        assertEquals("booking-1", id);
        assertEquals(Arrays.asList("evt9"), router.writeCalls);
        assertTrue(router.readCalls.isEmpty());
        assertEquals(Arrays.asList(Arrays.asList("ap-northeast-1", "evt9", "hold-1", "tok-1", "idem-1")),
            orchestrator.creates);
    }

    @Test
    void testRegionPlanUsesWriteRegionAsPrimaryThenFixedReadRegions() {
        FakeRouter router = new FakeRouter();
        router.writeRegions.put("evt1", "us-west-2");

        DistributedTicketingService.RegionPlan plan =
            service(router, new FakeOrchestrator(), new FakeRepo()).getRegionPlan("evt1");

        assertEquals("evt1", plan.getEventId());
        assertEquals("us-west-2", plan.getPrimaryRegion());
        assertEquals(Arrays.asList("us-west-2", "eu-west-1", "ap-northeast-1"), plan.getReadRegions());
    }

    @Test
    void testRegionPlanListsPrimaryTwiceWhenPrimaryIsAFixedReadRegion() {
        FakeRouter router = new FakeRouter();
        router.writeRegions.put("evt2", "eu-west-1");

        DistributedTicketingService.RegionPlan plan =
            service(router, new FakeOrchestrator(), new FakeRepo()).getRegionPlan("evt2");

        // Pinned as current behavior: no de-duplication of read regions.
        assertEquals(Arrays.asList("eu-west-1", "eu-west-1", "ap-northeast-1"), plan.getReadRegions());
    }

    /**
     * Cheap shape pins for the nested interfaces: each stays an interface with
     * exactly these operations, no default methods, no type parameters and no
     * constants.
     */
    @Test
    void testNestedInterfacesKeepTheirOperationsAndStayPlain() {
        Object[][] expected = {
            {DistributedTicketingService.RegionRouter.class, "routeReadRegion,routeWriteRegion"},
            {DistributedTicketingService.BookingOrchestrator.class, "createBooking,reconcile"},
            {DistributedTicketingService.MetricsSink.class, "record"},
            {DistributedTicketingService.GlobalEventRepository.class, "search"}
        };
        for (Object[] row : expected) {
            Class<?> type = (Class<?>) row[0];
            TreeSet<String> names = new TreeSet<>();
            for (Method m : type.getDeclaredMethods()) {
                names.add(m.getName());
                assertFalse(m.isDefault());
                assertFalse(Modifier.isStatic(m.getModifiers()));
            }
            assertTrue(type.isInterface(), type.getSimpleName());
            assertEquals(0, type.getTypeParameters().length, type.getSimpleName());
            assertEquals(0, type.getDeclaredFields().length, type.getSimpleName());
            assertEquals(new TreeSet<>(java.util.Arrays.asList(((String) row[1]).split(","))), names, type.getSimpleName());
        }
    }
}

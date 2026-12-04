import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Tests for the v3-distributed track: GlobalLoadBalancer,
 * DistributedNotificationService and BulkNotificationProcessor. Compile
 * against the v3-distributed folder (it carries its own copy of the shared
 * notification types).
 */
class DistributedNotificationServiceV3Test {

    /** Regional service double that records what it was asked. */
    static class FakeRegion implements RegionalNotificationService {
        private final String region;
        final List<String> sentUserIds = new ArrayList<>();
        final Map<String, Notification> stored = new HashMap<>();
        int statusCalls = 0;

        FakeRegion(String region) {
            this.region = region;
        }

        @Override
        public SendNotificationResponse send(SendNotificationRequest request) {
            sentUserIds.add(request.getUserId());
            return new SendNotificationResponse(region + "-n" + sentUserIds.size(),
                NotificationStatus.QUEUED, Instant.now());
        }

        @Override
        public Optional<Notification> getStatus(String notificationId) {
            statusCalls++;
            return Optional.ofNullable(stored.get(notificationId));
        }

        @Override
        public String getRegion() {
            return region;
        }
    }

    private static Notification notification(String userId) {
        return new Notification(userId, "t1", NotificationChannel.EMAIL,
            NotificationPriority.NORMAL, new HashMap<>(), "body");
    }

    /**
     * DistributedNotificationService has no shutdown method and its replicator
     * pool uses non-daemon threads, so a test JVM would not exit. Shut the
     * replicator down reflectively.
     */
    private static void closeReplicator(DistributedNotificationService service) throws Exception {
        Field field = DistributedNotificationService.class.getDeclaredField("replicator");
        field.setAccessible(true);
        ((CrossRegionReplicator) field.get(service)).shutdown();
    }

    private static GlobalLoadBalancer balancer() {
        Map<String, List<String>> prefs = new HashMap<>();
        prefs.put("eu", Arrays.asList("eu-west-1", "us-east-1"));
        prefs.put("ap", Arrays.asList("ap-south-1", "eu-west-1", "us-east-1"));
        return new GlobalLoadBalancer(prefs);
    }

    private static SendNotificationRequest request(String userId) {
        return new SendNotificationRequest(userId, "t1", NotificationChannel.EMAIL,
            NotificationPriority.NORMAL, new HashMap<>(), null, null);
    }

    @Test
    void testLoadBalancerPicksFirstPreferenceAndDefaultsForUnknownRegion() {
        GlobalLoadBalancer lb = balancer();

        assertEquals("eu-west-1", lb.getBestRegion("eu"));
        assertEquals("ap-south-1", lb.getBestRegion("ap"));
        assertEquals("us-east-1", lb.getBestRegion("mars"));
    }

    @Test
    void testRegionBecomesUnhealthyOnlyAfterThreeConsecutiveFailures() {
        GlobalLoadBalancer lb = balancer();

        lb.updateHealth("eu-west-1", false);
        lb.updateHealth("eu-west-1", false);
        assertEquals("eu-west-1", lb.getBestRegion("eu"));

        lb.updateHealth("eu-west-1", false);
        assertEquals("us-east-1", lb.getBestRegion("eu"));
    }

    @Test
    void testSuccessResetsFailureCountAndRestoresRegion() {
        GlobalLoadBalancer lb = balancer();
        lb.updateHealth("eu-west-1", false);
        lb.updateHealth("eu-west-1", false);
        lb.updateHealth("eu-west-1", true);
        lb.updateHealth("eu-west-1", false);
        lb.updateHealth("eu-west-1", false);
        // Only two failures since the success, so still healthy.
        assertEquals("eu-west-1", lb.getBestRegion("eu"));

        lb.updateHealth("eu-west-1", false);
        assertEquals("us-east-1", lb.getBestRegion("eu"));

        lb.updateHealth("eu-west-1", true);
        assertEquals("eu-west-1", lb.getBestRegion("eu"));
    }

    @Test
    void testLoadBalancerFallsBackToFirstPreferenceWhenAllRegionsDown() {
        GlobalLoadBalancer lb = balancer();
        for (String region : new String[] {"eu-west-1", "us-east-1"}) {
            for (int i = 0; i < 3; i++) {
                lb.updateHealth(region, false);
            }
        }

        assertEquals("eu-west-1", lb.getBestRegion("eu"));
    }

    @Test
    void testSendRoutesToBestHealthyRegionAndReturnsItsResponse() throws Exception {
        FakeRegion eu = new FakeRegion("eu-west-1");
        FakeRegion us = new FakeRegion("us-east-1");
        Map<String, RegionalNotificationService> regions = new LinkedHashMap<>();
        regions.put("eu-west-1", eu);
        regions.put("us-east-1", us);
        GlobalLoadBalancer lb = balancer();
        DistributedNotificationService service =
            new DistributedNotificationService("us-east-1", regions, lb);
        try {
            SendNotificationResponse first = service.send(request("alice"), "eu");
            assertEquals("eu-west-1-n1", first.getNotificationId());
            assertEquals(Arrays.asList("alice"), eu.sentUserIds);
            assertTrue(us.sentUserIds.isEmpty());

            for (int i = 0; i < 3; i++) {
                lb.updateHealth("eu-west-1", false);
            }
            SendNotificationResponse second = service.send(request("bob"), "eu");
            assertEquals("us-east-1-n1", second.getNotificationId());
            assertEquals(Arrays.asList("bob"), us.sentUserIds);
            assertEquals(1, eu.sentUserIds.size());
        } finally {
            closeReplicator(service);
        }
    }

    @Test
    void testGetStatusPrefersLocalRegionWithoutFanOut() throws Exception {
        FakeRegion local = new FakeRegion("us-east-1");
        FakeRegion remote = new FakeRegion("eu-west-1");
        Notification n = notification("alice");
        local.stored.put(n.getNotificationId(), n);
        Map<String, RegionalNotificationService> regions = new LinkedHashMap<>();
        regions.put("us-east-1", local);
        regions.put("eu-west-1", remote);
        DistributedNotificationService service =
            new DistributedNotificationService("us-east-1", regions, balancer());
        try {
            Optional<Notification> found = service.getStatus(n.getNotificationId());

            assertTrue(found.isPresent());
            assertSame(n, found.get());
            assertEquals(1, local.statusCalls);
            assertEquals(0, remote.statusCalls);
        } finally {
            closeReplicator(service);
        }
    }

    @Test
    void testGetStatusFansOutToOtherRegionsAndReturnsEmptyWhenUnknown() throws Exception {
        FakeRegion local = new FakeRegion("us-east-1");
        FakeRegion remote = new FakeRegion("eu-west-1");
        Notification n = notification("alice");
        remote.stored.put(n.getNotificationId(), n);
        Map<String, RegionalNotificationService> regions = new LinkedHashMap<>();
        regions.put("us-east-1", local);
        regions.put("eu-west-1", remote);
        DistributedNotificationService service =
            new DistributedNotificationService("us-east-1", regions, balancer());
        try {
            assertSame(n, service.getStatus(n.getNotificationId()).get());
            assertEquals(1, local.statusCalls);
            assertEquals(1, remote.statusCalls);

            assertFalse(service.getStatus("no-such-id").isPresent());
            assertEquals(2, local.statusCalls);
            assertEquals(2, remote.statusCalls);
        } finally {
            closeReplicator(service);
        }
    }

    /** NotificationService double for bulk tests: fails for one user id. */
    static class RecordingService implements NotificationService {
        final List<SendNotificationRequest> requests =
            Collections.synchronizedList(new ArrayList<>());
        private final String failingUser;

        RecordingService(String failingUser) {
            this.failingUser = failingUser;
        }

        @Override
        public SendNotificationResponse send(SendNotificationRequest request) {
            requests.add(request);
            if (request.getUserId().equals(failingUser)) {
                throw new IllegalStateException("boom");
            }
            return new SendNotificationResponse("id-" + request.getUserId(),
                NotificationStatus.QUEUED, Instant.now());
        }

        @Override
        public Optional<Notification> getStatus(String notificationId) {
            return Optional.empty();
        }

        @Override
        public boolean cancel(String notificationId) {
            return false;
        }
    }

    @Test
    void testBulkProcessorSendsEveryUserAcrossBatchesAndCountsFailures() {
        RecordingService recorder = new RecordingService("u3");
        BulkNotificationProcessor processor = new BulkNotificationProcessor(recorder, 2, 2);
        Map<String, String> vars = new HashMap<>();
        vars.put("promo", "x");
        BulkNotificationRequest bulk = new BulkNotificationRequest(
            Arrays.asList("u1", "u2", "u3", "u4", "u5"), "promo-template",
            NotificationChannel.PUSH, NotificationPriority.LOW, vars, null);

        BulkResult result = processor.processBulk(bulk);
        processor.shutdown();

        assertEquals(5, result.getTotal());
        assertEquals(4, result.getSent());
        assertEquals(1, result.getFailed());
        assertEquals(5, recorder.requests.size());
        for (SendNotificationRequest sent : recorder.requests) {
            assertEquals("promo-template", sent.getTemplateId());
            assertEquals(NotificationChannel.PUSH, sent.getChannel());
            assertEquals(NotificationPriority.LOW, sent.getPriority());
            assertEquals("x", sent.getVariables().get("promo"));
            assertNull(sent.getIdempotencyKey());
        }
    }

    @Test
    void testBulkProcessorWithNoUsersReturnsZeroCounts() {
        RecordingService recorder = new RecordingService(null);
        BulkNotificationProcessor processor = new BulkNotificationProcessor(recorder, 2, 10);

        BulkResult result = processor.processBulk(new BulkNotificationRequest(
            new ArrayList<>(), "t", NotificationChannel.EMAIL,
            NotificationPriority.NORMAL, new HashMap<>(), null));
        processor.shutdown();

        assertEquals(0, result.getTotal());
        assertEquals(0, result.getSent());
        assertEquals(0, result.getFailed());
        assertTrue(recorder.requests.isEmpty());
    }
}

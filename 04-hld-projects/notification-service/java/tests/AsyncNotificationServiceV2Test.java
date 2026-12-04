import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Tests for the v2-scaled track: AsyncNotificationService, the priority queue
 * and the dead letter queue. Compile against the v2-scaled folder.
 */
class AsyncNotificationServiceV2Test {

    private InMemoryTemplateService templateService;
    private InMemoryPreferenceService preferenceService;
    private InMemoryNotificationRepository repository;
    private AsyncNotificationService service;

    @BeforeEach
    void setUp() {
        templateService = new InMemoryTemplateService();
        preferenceService = new InMemoryPreferenceService();
        repository = new InMemoryNotificationRepository();
        ChannelRouter router = new ChannelRouter();
        router.registerProvider(new EmailProvider("test-email"));

        templateService.saveTemplate(new NotificationTemplate(
            "welcome", NotificationChannel.EMAIL, "Welcome", "Welcome {{name}}!",
            "Hello {{name}}", Arrays.asList("name")));

        // Give every test user an email address so queued messages are delivered
        // instead of entering the 60 second retry schedule.
        for (String userId : new String[] {"u1", "u2", "u3"}) {
            UserPreferences prefs = new UserPreferences(userId);
            prefs.setEmailAddress(userId + "@example.com");
            preferenceService.savePreferences(prefs);
        }

        service = new AsyncNotificationService(
            templateService, router, preferenceService, repository, 2);
    }

    @AfterEach
    void tearDown() {
        service.shutdown();
    }

    private SendNotificationRequest request(String userId, NotificationPriority priority) {
        Map<String, String> vars = new HashMap<>();
        vars.put("name", "Ann");
        return new SendNotificationRequest(userId, "welcome", NotificationChannel.EMAIL,
            priority, vars, null, null);
    }

    private Notification awaitStatus(String id, NotificationStatus wanted) throws InterruptedException {
        for (int i = 0; i < 100; i++) {
            Optional<Notification> found = service.getStatus(id);
            if (found.isPresent() && found.get().getStatus() == wanted) {
                return found.get();
            }
            Thread.sleep(50);
        }
        fail("notification never reached " + wanted);
        return null;
    }

    @Test
    void testSendReturnsQueuedWithEstimateAndStoresNotification() {
        Instant before = Instant.now();
        SendNotificationResponse response = service.send(request("u1", NotificationPriority.HIGH));
        Instant after = Instant.now();

        assertEquals(NotificationStatus.QUEUED, response.getStatus());
        assertNotNull(response.getNotificationId());
        assertTrue(service.getStatus(response.getNotificationId()).isPresent());
        // HIGH priority estimate is 30 seconds from now.
        assertFalse(response.getEstimatedDelivery().isBefore(before.plusSeconds(30)));
        assertFalse(response.getEstimatedDelivery().isAfter(after.plusSeconds(30)));
    }

    private void assertEstimate(NotificationPriority priority, long seconds) {
        Instant before = Instant.now();
        SendNotificationResponse response = service.send(request("u1", priority));
        Instant after = Instant.now();

        assertFalse(response.getEstimatedDelivery().isBefore(before.plusSeconds(seconds)));
        assertFalse(response.getEstimatedDelivery().isAfter(after.plusSeconds(seconds)));
    }

    @Test
    void testEstimatedDeliveryDependsOnPriority() {
        assertEstimate(NotificationPriority.CRITICAL, 1);
        assertEstimate(NotificationPriority.HIGH, 30);
        assertEstimate(NotificationPriority.NORMAL, 300);
        assertEstimate(NotificationPriority.LOW, 3600);
    }

    @Test
    void testWorkerDeliversNotificationAsynchronously() throws InterruptedException {
        SendNotificationResponse response = service.send(request("u1", NotificationPriority.CRITICAL));

        Notification delivered = awaitStatus(response.getNotificationId(), NotificationStatus.DELIVERED);
        assertNotNull(delivered.getSentAt());
        assertNotNull(delivered.getDeliveredAt());
        assertEquals(0, delivered.getAttemptCount());
        assertEquals("Hello Ann", delivered.getRenderedContent());
        assertEquals(0, service.getDlqSize());
    }

    @Test
    void testOptedOutUserIsRejectedBeforeQueueing() {
        UserPreferences prefs = new UserPreferences("u1");
        prefs.setEmailEnabled(false);
        preferenceService.savePreferences(prefs);

        assertThrows(UserOptedOutException.class,
            () -> service.send(request("u1", NotificationPriority.NORMAL)));
        assertTrue(repository.findByUserId("u1").isEmpty());
    }

    @Test
    void testUnknownTemplateIsRejected() {
        SendNotificationRequest bad = new SendNotificationRequest("u1", "missing",
            NotificationChannel.EMAIL, NotificationPriority.NORMAL, new HashMap<>(), null, null);

        assertThrows(TemplateNotFoundException.class, () -> service.send(bad));
        assertTrue(repository.findByUserId("u1").isEmpty());
    }

    @Test
    void testCancelIsNotSupportedOnceQueued() {
        SendNotificationResponse response = service.send(request("u1", NotificationPriority.LOW));

        assertFalse(service.cancel(response.getNotificationId()));
        assertTrue(service.getStatus(response.getNotificationId()).isPresent());
    }

    @Test
    void testPriorityQueueOrdersByPriorityThenEnqueueTime() throws InterruptedException {
        PriorityNotificationQueue queue = new PriorityNotificationQueue();
        UserPreferences prefs = new UserPreferences("u1");
        NotificationPriority[] enqueueOrder = {
            NotificationPriority.LOW, NotificationPriority.NORMAL,
            NotificationPriority.CRITICAL, NotificationPriority.HIGH,
            NotificationPriority.NORMAL
        };
        String[] ids = new String[enqueueOrder.length];
        for (int i = 0; i < enqueueOrder.length; i++) {
            Notification n = new Notification("u1", "welcome", NotificationChannel.EMAIL,
                enqueueOrder[i], new HashMap<>(), "body" + i);
            ids[i] = n.getNotificationId();
            queue.enqueue(new NotificationMessage(n, prefs));
            Thread.sleep(5);
        }
        assertEquals(5, queue.size());

        assertEquals(ids[2], queue.poll(1, TimeUnit.SECONDS).getNotification().getNotificationId());
        assertEquals(ids[3], queue.poll(1, TimeUnit.SECONDS).getNotification().getNotificationId());
        // Two NORMAL messages leave in enqueue order.
        assertEquals(ids[1], queue.poll(1, TimeUnit.SECONDS).getNotification().getNotificationId());
        assertEquals(ids[4], queue.poll(1, TimeUnit.SECONDS).getNotification().getNotificationId());
        assertEquals(ids[0], queue.poll(1, TimeUnit.SECONDS).getNotification().getNotificationId());
        assertNull(queue.poll(10, TimeUnit.MILLISECONDS));
        assertEquals(0, queue.size());
    }

    @Test
    void testDeadLetterQueueIsFifoAndPollEmptyReturnsNull() {
        DeadLetterQueue dlq = new DeadLetterQueue();
        UserPreferences prefs = new UserPreferences("u1");
        Notification first = new Notification("u1", "t", NotificationChannel.EMAIL,
            NotificationPriority.NORMAL, new HashMap<>(), "a");
        Notification second = new Notification("u1", "t", NotificationChannel.EMAIL,
            NotificationPriority.NORMAL, new HashMap<>(), "b");

        assertNull(dlq.poll());
        dlq.add(new NotificationMessage(first, prefs));
        dlq.add(new NotificationMessage(second, prefs));

        assertEquals(2, dlq.size());
        assertEquals(first.getNotificationId(), dlq.poll().getNotification().getNotificationId());
        assertEquals(second.getNotificationId(), dlq.poll().getNotification().getNotificationId());
        assertEquals(0, dlq.size());
    }
}

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

class NotificationBridgeV3Test {

    @Test
    @DisplayName("Urgent notification switches sender at runtime")
    void testUrgentSwitchesSender() {
        UrgentNotification notification = new UrgentNotification(new EmailSender("ops@example.com"));
        DeliveryReceipt email = notification.notify("db latency", "incident-7");
        notification.setSender(new SmsSender("+15551234567"));
        DeliveryReceipt sms = notification.notify("db latency", "incident-7");
        assertEquals("email", email.getChannel());
        assertEquals("ops@example.com", email.getRecipient());
        assertEquals("HIGH", email.getPriority());
        assertEquals("sms", sms.getChannel());
        assertEquals("+15551234567", sms.getRecipient());
        assertEquals("Urgent: incident-7", sms.getSubject());
        assertEquals("db latency", sms.getBody());
    }

    @Test
    @DisplayName("Routine notification uses update subject and normal priority")
    void testRoutine() {
        DeliveryReceipt receipt = new RoutineNotification(new InAppSender("user-1")).notify("body", "weekly");
        assertEquals("in-app", receipt.getChannel());
        assertEquals("Update: weekly", receipt.getSubject());
        assertEquals("NORMAL", receipt.getPriority());
    }

    @Test
    @DisplayName("Digest sends one low-priority receipt per sender")
    void testDigest() {
        DigestNotification digest = new DigestNotification(Arrays.asList(
            new EmailSender("team@example.com"), new InAppSender("user-123")));
        List<DeliveryReceipt> receipts = digest.notify("3 alerts pending", "daily-summary");
        assertEquals(2, receipts.size());
        assertEquals("email", receipts.get(0).getChannel());
        assertEquals("in-app", receipts.get(1).getChannel());
        assertTrue(receipts.stream().allMatch(r -> "LOW".equals(r.getPriority())));
        assertTrue(receipts.stream().allMatch(r -> "Digest: daily-summary".equals(r.getSubject())));
    }

    @Test
    @DisplayName("Digest with no senders returns an empty list")
    void testDigestEmpty() {
        assertTrue(new DigestNotification(new ArrayList<>()).notify("x", "y").isEmpty());
    }

    @Test
    @DisplayName("Digest copies the sender list")
    void testDigestCopiesList() {
        List<MessageSender> senders = new ArrayList<>();
        senders.add(new EmailSender("a@example.com"));
        DigestNotification digest = new DigestNotification(senders);
        senders.add(new SmsSender("+1"));
        assertEquals(1, digest.notify("x", "y").size());
    }

    @Test
    @DisplayName("Notification with a null sender fails on notify")
    void testNullSender() {
        UrgentNotification notification = new UrgentNotification(null);
        assertThrows(NullPointerException.class, () -> notification.notify("x", "y"));
    }
}

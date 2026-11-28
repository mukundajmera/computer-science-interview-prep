package tests;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import v3_optimized.EmailMessage;
import v3_optimized.EmailService;
import v3_optimized.EmailService.IngestionQueue;
import v3_optimized.EmailService.RateLimitExceededException;
import v3_optimized.Mailbox;
import v3_optimized.ThreadAggregator;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

public class EmailServiceV3Test {
    private EmailService emailService;

    @BeforeEach
    public void setup() {
        emailService = new EmailService(Arrays.asList("viagra", "lottery", "free money"));
    }

    private EmailMessage msg(String sender, String to, String subject) {
        return new EmailMessage(sender, Arrays.asList(to), null, null, subject, "", null, null, null);
    }

    // --- Parity tests: v3 must keep every v1/v2 guarantee ---

    @Test
    public void testSendAndReceiveEmailDelivery() {
        EmailMessage m = new EmailMessage("alice@demo.com", Arrays.asList("bob@demo.com"), null, null,
                "Hello", "How are you?", null, null, null);
        emailService.sendEmail("alice@demo.com", m);

        Mailbox aliceMailbox = emailService.getMailbox("alice@demo.com");
        assertEquals(1, aliceMailbox.getMessagesInFolder("Sent").size());

        Mailbox bobMailbox = emailService.getMailbox("bob@demo.com");
        assertEquals(1, bobMailbox.getMessagesInFolder("Inbox").size());
        assertEquals("Hello", bobMailbox.getMessagesInFolder("Inbox").get(0).getSubject());
    }

    @Test
    public void testConversationThreadAggregation() {
        EmailMessage msg1 = new EmailMessage("alice@demo.com", Arrays.asList("bob@demo.com"), null, null,
                "Project", "Let's start", null, null, null);
        emailService.sendEmail("alice@demo.com", msg1);

        EmailMessage msg2 = new EmailMessage("bob@demo.com", Arrays.asList("alice@demo.com"), null, null,
                "Re: Project", "Sure", null, msg1.getMessageId(), Arrays.asList(msg1.getMessageId()));
        emailService.sendEmail("bob@demo.com", msg2);

        List<List<EmailMessage>> threads = emailService.getConversationsInFolder("alice@demo.com", "Inbox");
        assertEquals(1, threads.size());
        assertEquals(1, threads.get(0).size());
    }

    @Test
    public void testFolderFilteringAndUnreadCounter() {
        emailService.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "Subject 1"));
        emailService.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "Subject 2"));

        Mailbox bobMailbox = emailService.getMailbox("bob@demo.com");
        assertEquals(2, bobMailbox.getUnreadCount("Inbox"));

        EmailMessage first = bobMailbox.getMessagesInFolder("Inbox").get(0);
        first.markAsRead();
        assertEquals(1, bobMailbox.getUnreadCount("Inbox"));

        EmailMessage second = bobMailbox.getMessagesInFolder("Inbox").get(1);
        bobMailbox.moveMessage(second.getMessageId(), "Trash");
        assertEquals(1, bobMailbox.getMessagesInFolder("Inbox").size());
        assertEquals(1, bobMailbox.getMessagesInFolder("Trash").size());
    }

    @Test
    public void testAttachmentMetadataSeparation() {
        EmailMessage m = new EmailMessage("alice@demo.com", Arrays.asList("bob@demo.com"), null, null,
                "Photos", "See attached", Arrays.asList("s3://bucket/photo1.jpg"), null, null);
        emailService.sendEmail("alice@demo.com", m);

        Mailbox bobMailbox = emailService.getMailbox("bob@demo.com");
        EmailMessage received = bobMailbox.getMessagesInFolder("Inbox").get(0);
        assertEquals(1, received.getAttachmentReferences().size());
        assertEquals("s3://bucket/photo1.jpg", received.getAttachmentReferences().get(0));
    }

    @Test
    public void testSpamKeywordClassification() {
        emailService.sendEmail("alice@demo.com",
            new EmailMessage("alice@demo.com", Arrays.asList("bob@demo.com"), null, null,
                "Hello", "How are you?", null, null, null));
        emailService.sendEmail("eve@demo.com",
            new EmailMessage("eve@demo.com", Arrays.asList("bob@demo.com"), null, null,
                "Win Free Money", "Click here", null, null, null));

        Mailbox bobMailbox = emailService.getMailbox("bob@demo.com");
        assertEquals(1, bobMailbox.getMessagesInFolder("Inbox").size());
        assertEquals(1, bobMailbox.getMessagesInFolder("Spam").size());
        assertEquals("Win Free Money", bobMailbox.getMessagesInFolder("Spam").get(0).getSubject());
    }

    // --- v2 item 1: asynchronous, fail-closed inbound ingestion ---

    @Test
    public void testInboundEnqueueThenProcess() {
        EmailMessage m = msg("ext@yahoo.example", "bob@demo.com", "External");
        assertTrue(emailService.receiveEmailInbound("bob@demo.com", m));
        Mailbox bobMailbox = emailService.getMailbox("bob@demo.com");
        assertEquals(0, bobMailbox.getMessagesInFolder("Inbox").size());
        assertEquals(1, emailService.ingestionQueue.depth());

        assertEquals(1, emailService.processPending());
        assertEquals(1, bobMailbox.getMessagesInFolder("Inbox").size());
        assertEquals(0, emailService.ingestionQueue.depth());
    }

    @Test
    public void testInboundFailsClosedWhenQueueDown() {
        emailService.ingestionQueue.injectFailures(1);
        EmailMessage m = msg("ext@yahoo.example", "bob@demo.com", "Retry me");
        assertFalse(emailService.receiveEmailInbound("bob@demo.com", m));
        assertEquals(0, emailService.ingestionQueue.depth());

        assertTrue(emailService.receiveEmailInbound("bob@demo.com", m));
        assertEquals(1, emailService.processPending());
        assertEquals(1, emailService.getMailbox("bob@demo.com").getMessagesInFolder("Inbox").size());
    }

    @Test
    public void testInboundSpamRoutedAfterProcessing() {
        EmailMessage spam = new EmailMessage("eve@demo.com", Arrays.asList("bob@demo.com"), null, null,
                "Win Free Money", "Click here", null, null, null);
        assertTrue(emailService.receiveEmailInbound("bob@demo.com", spam));
        assertEquals(0, emailService.getMailbox("bob@demo.com").getMessagesInFolder("Spam").size());
        emailService.processPending();
        assertEquals(1, emailService.getMailbox("bob@demo.com").getMessagesInFolder("Spam").size());
    }

    @Test
    public void testInboundFifoOrderPreserved() {
        for (int i = 0; i < 3; i++) {
            emailService.receiveEmailInbound("bob@demo.com", msg("ext@demo.com", "bob@demo.com", "m" + i));
        }
        emailService.processPending();
        List<EmailMessage> inbox = emailService.getMailbox("bob@demo.com").getMessagesInFolder("Inbox");
        assertEquals("m0", inbox.get(0).getSubject());
        assertEquals("m1", inbox.get(1).getSubject());
        assertEquals("m2", inbox.get(2).getSubject());
    }

    // --- v2 item 2: outbound rate limiting ---

    private static class FakeClock {
        long now = 1_000_000L;
        long get() { return now; }
        void advance(long millis) { now += millis; }
    }

    private EmailService rateLimitedService(FakeClock clock, int maxSends) {
        return new EmailService(null, maxSends, 60_000L, clock::get, new IngestionQueue(),
                new EmailService.ObjectStore(), new EmailService.NotificationService(),
                new EmailService.PerUserSearchIndex());
    }

    @Test
    public void testRateLimitAllowsWithinWindow() {
        FakeClock clock = new FakeClock();
        EmailService service = rateLimitedService(clock, 3);
        for (int i = 0; i < 3; i++) {
            service.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "n" + i));
        }
        assertEquals(3, service.getMailbox("bob@demo.com").getMessagesInFolder("Inbox").size());
    }

    @Test
    public void testRateLimitBlocksOverLimit() {
        FakeClock clock = new FakeClock();
        EmailService service = rateLimitedService(clock, 2);
        service.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "n0"));
        service.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "n1"));
        assertThrows(RateLimitExceededException.class,
            () -> service.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "n2")));
        assertEquals(2, service.getMailbox("bob@demo.com").getMessagesInFolder("Inbox").size());
        assertEquals(2, service.getMailbox("alice@demo.com").getMessagesInFolder("Sent").size());
    }

    @Test
    public void testRateLimitWindowResets() {
        FakeClock clock = new FakeClock();
        EmailService service = rateLimitedService(clock, 1);
        service.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "first"));
        assertThrows(RateLimitExceededException.class,
            () -> service.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "second")));
        clock.advance(61_000L);
        service.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "after window"));
        List<EmailMessage> inbox = service.getMailbox("bob@demo.com").getMessagesInFolder("Inbox");
        assertEquals(2, inbox.size());
        assertEquals("after window", inbox.get(1).getSubject());
    }

    @Test
    public void testRateLimitIsPerSender() {
        FakeClock clock = new FakeClock();
        EmailService service = rateLimitedService(clock, 1);
        service.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "from alice"));
        service.sendEmail("bob@demo.com", msg("bob@demo.com", "alice@demo.com", "from bob"));
        assertEquals(1, service.getMailbox("alice@demo.com").getMessagesInFolder("Inbox").size());
    }

    // --- v2 item 3: order-independent threading ---

    private EmailMessage timedMsg(String subject, long epochSecond, String inReplyTo, List<String> references) {
        EmailMessage m = new EmailMessage("x@demo.com", Arrays.asList("y@demo.com"), null, null,
                subject, "", null, inReplyTo, references);
        m.overrideTimestampForTesting(Instant.ofEpochSecond(epochSecond));
        return m;
    }

    @Test
    public void testThreadingReplyArrivingBeforeParent() {
        EmailMessage parent = timedMsg("Parent", 1L, null, null);
        EmailMessage reply = timedMsg("Re: Parent", 2L, parent.getMessageId(),
                Arrays.asList(parent.getMessageId()));
        // v1 bug scenario: the reply appears BEFORE its parent in the list.
        List<List<EmailMessage>> threads = ThreadAggregator.groupMessagesIntoThreads(
                Arrays.asList(reply, parent));
        assertEquals(1, threads.size());
        assertEquals(2, threads.get(0).size());
        assertEquals("Parent", threads.get(0).get(0).getSubject());
        assertEquals("Re: Parent", threads.get(0).get(1).getSubject());
    }

    @Test
    public void testThreadingMultiLevelChainShuffled() {
        EmailMessage m1 = timedMsg("Root", 1L, null, null);
        EmailMessage m2 = timedMsg("Re: Root", 2L, m1.getMessageId(), Arrays.asList(m1.getMessageId()));
        EmailMessage m3 = timedMsg("Re: Re: Root", 3L, m2.getMessageId(),
                Arrays.asList(m1.getMessageId(), m2.getMessageId()));
        List<List<EmailMessage>> threads = ThreadAggregator.groupMessagesIntoThreads(
                Arrays.asList(m3, m1, m2));
        assertEquals(1, threads.size());
        assertEquals(3, threads.get(0).size());
        assertEquals("Root", threads.get(0).get(0).getSubject());
        assertEquals("Re: Re: Root", threads.get(0).get(2).getSubject());
    }

    @Test
    public void testThreadingDeepChainOutOfOrder() {
        // Java EmailMessage header fields are immutable, so the true
        // header-cycle guard is exercised in the Python suite; here we cover
        // the deepest shuffled chain case.
        EmailMessage a = timedMsg("A", 1L, null, null);
        EmailMessage b = timedMsg("B", 2L, a.getMessageId(), Arrays.asList(a.getMessageId()));
        EmailMessage c = timedMsg("C", 3L, b.getMessageId(), Arrays.asList(b.getMessageId()));
        List<List<EmailMessage>> threads = ThreadAggregator.groupMessagesIntoThreads(
                Arrays.asList(c, b, a));
        assertEquals(1, threads.size());
        assertEquals(3, threads.get(0).size());
    }

    @Test
    public void testThreadingUnknownReferenceStartsNewThread() {
        EmailMessage orphan = timedMsg("Orphan reply", 1L, "missing@elsewhere",
                Arrays.asList("missing@elsewhere"));
        List<List<EmailMessage>> threads = ThreadAggregator.groupMessagesIntoThreads(
                Arrays.asList(orphan));
        assertEquals(1, threads.size());
        assertEquals("Orphan reply", threads.get(0).get(0).getSubject());
    }

    // --- v3 item 3: body offload to object storage (PITFALLS #4) ---

    @Test
    public void testBodyOffloadedOnceForAllCopies() {
        // The "50 recipients, 50 copies?" probe: one physical body, shared ref.
        EmailMessage m = new EmailMessage("alice@demo.com",
                Arrays.asList("bob@demo.com", "carol@demo.com"), null, null,
                "Hi", "shared body bytes", null, null, null);
        emailService.sendEmail("alice@demo.com", m);

        assertEquals(1, emailService.objectStore.getPutCount());
        String bodyRef = m.getBodyRef();
        assertNotNull(bodyRef);
        assertEquals("shared body bytes", emailService.objectStore.get(bodyRef));

        EmailMessage sent = emailService.getMailbox("alice@demo.com").getMessagesInFolder("Sent").get(0);
        EmailMessage bob = emailService.getMailbox("bob@demo.com").getMessagesInFolder("Inbox").get(0);
        EmailMessage carol = emailService.getMailbox("carol@demo.com").getMessagesInFolder("Inbox").get(0);
        assertEquals(bodyRef, sent.getBodyRef());
        assertEquals(bodyRef, bob.getBodyRef());
        assertEquals(bodyRef, carol.getBodyRef());
    }

    @Test
    public void testBodyLazyLoadsAfterOffload() {
        EmailMessage m = new EmailMessage("alice@demo.com", Arrays.asList("bob@demo.com"), null, null,
                "Hi", "lazy me", null, null, null);
        emailService.sendEmail("alice@demo.com", m);

        EmailMessage received = emailService.getMailbox("bob@demo.com").getMessagesInFolder("Inbox").get(0);
        // peekBody must not cache; getBody lazy-loads and caches.
        assertEquals("lazy me", received.peekBody());
        assertNull(receivedBodyCache(received));
        assertEquals("lazy me", received.getBody());
        assertEquals("lazy me", receivedBodyCache(received));
    }

    /** White-box read of the private inline cache for the lazy-load test. */
    private static String receivedBodyCache(EmailMessage m) {
        try {
            java.lang.reflect.Field f = EmailMessage.class.getDeclaredField("body");
            f.setAccessible(true);
            return (String) f.get(m);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    public void testInboundOffloadsBeforeEnqueueAndFailsClosedOnStoreOutage() {
        emailService.objectStore.injectFailures(1);
        EmailMessage m = new EmailMessage("ext@yahoo.example", Arrays.asList("bob@demo.com"), null, null,
                "Body first", "payload", null, null, null);
        // Store down: transient 4xx, nothing queued (fail closed).
        assertFalse(emailService.receiveEmailInbound("bob@demo.com", m));
        assertEquals(0, emailService.ingestionQueue.depth());

        // MTA retry: body durable, then queued, then processed.
        assertTrue(emailService.receiveEmailInbound("bob@demo.com", m));
        assertEquals(1, emailService.processPending());
        EmailMessage received = emailService.getMailbox("bob@demo.com").getMessagesInFolder("Inbox").get(0);
        assertEquals("payload", received.getBody());
    }

    // --- v3 item 1: per-user partitioned search index (PITFALLS #2) ---

    @Test
    public void testSearchUsesOnlyTheSearchingUsersPartition() {
        emailService.sendEmail("alice@demo.com",
                new EmailMessage("alice@demo.com", Arrays.asList("bob@demo.com"), null, null,
                        "quarterly report", "numbers", null, null, null));
        emailService.sendEmail("dave@demo.com",
                new EmailMessage("dave@demo.com", Arrays.asList("carol@demo.com"), null, null,
                        "quarterly budget", "other numbers", null, null, null));

        // Bob's search only touches his own partition: Carol's matching
        // mail is invisible to him.
        List<EmailMessage> results = emailService.searchMessages("bob@demo.com", "quarterly");
        assertEquals(1, results.size());
        assertEquals("quarterly report", results.get(0).getSubject());
        results = emailService.searchMessages("carol@demo.com", "quarterly");
        assertEquals(1, results.size());
        assertEquals("quarterly budget", results.get(0).getSubject());
        // The partitions are independent per user.
        assertEquals(1, emailService.searchIndex.partitionSize("bob@demo.com"));
        assertEquals(1, emailService.searchIndex.partitionSize("carol@demo.com"));
    }

    @Test
    public void testSearchMatchesBodyAfterOffload() {
        emailService.sendEmail("alice@demo.com",
                new EmailMessage("alice@demo.com", Arrays.asList("bob@demo.com"), null, null,
                        "Hi", "s3tr0n unique term", null, null, null));
        EmailMessage received = emailService.getMailbox("bob@demo.com").getMessagesInFolder("Inbox").get(0);
        assertNotNull(received.getBodyRef());  // body offloaded
        List<EmailMessage> results = emailService.searchMessages("bob@demo.com", "s3tr0n");
        assertEquals(1, results.size());
        assertEquals(received.getMessageId(), results.get(0).getMessageId());
    }

    @Test
    public void testSearchResultsMatchV2SemanticsAndOrder() {
        // Sender's Sent copy is searchable too (v2 searches Inbox/Sent/Drafts).
        emailService.sendEmail("alice@demo.com",
                new EmailMessage("alice@demo.com", Arrays.asList("bob@demo.com"), null, null,
                        "hello there", "b", null, null, null));
        List<EmailMessage> aliceResults = emailService.searchMessages("alice@demo.com", "hello");
        assertEquals(1, aliceResults.size());
        assertTrue(aliceResults.get(0).isRead());  // the Sent copy
        List<EmailMessage> bobResults = emailService.searchMessages("bob@demo.com", "hello");
        assertEquals(1, bobResults.size());
        assertFalse(bobResults.get(0).isRead());  // the Inbox copy
        // Spam is not in the searched folders (v2 semantics).
        emailService.sendEmail("eve@demo.com",
                new EmailMessage("eve@demo.com", Arrays.asList("bob@demo.com"), null, null,
                        "hello spam", "free money", null, null, null));
        bobResults = emailService.searchMessages("bob@demo.com", "hello");
        assertEquals(1, bobResults.size());
    }

    // --- v3 item 2: real-time new-mail notifications (FOLLOW-UPS #1) ---

    private static class EventCollector implements Consumer<Map<String, Object>> {
        final List<Map<String, Object>> events = new ArrayList<>();
        @Override
        public void accept(Map<String, Object> event) {
            events.add(event);
        }
    }

    @Test
    public void testNewMailNotificationOnSend() {
        EventCollector collector = new EventCollector();
        emailService.notifications.subscribe("bob@demo.com", collector);
        emailService.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "S1"));
        emailService.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "S2"));

        assertEquals(2, collector.events.size());
        assertEquals("NEW_MAIL", collector.events.get(0).get("type"));
        assertEquals("Inbox", collector.events.get(0).get("folder"));
        assertEquals(1, collector.events.get(0).get("unread_count"));
        assertEquals(2, collector.events.get(1).get("unread_count"));
    }

    @Test
    public void testNotificationForSpamFolder() {
        EventCollector collector = new EventCollector();
        emailService.notifications.subscribe("bob@demo.com", collector);
        emailService.sendEmail("eve@demo.com",
                new EmailMessage("eve@demo.com", Arrays.asList("bob@demo.com"), null, null,
                        "Win Free Money", "Click here", null, null, null));
        assertEquals(1, collector.events.size());
        assertEquals("Spam", collector.events.get(0).get("folder"));
        assertEquals(1, collector.events.get(0).get("unread_count"));
    }

    @Test
    public void testNotificationAfterAsyncProcessing() {
        EventCollector collector = new EventCollector();
        emailService.notifications.subscribe("bob@demo.com", collector);
        emailService.receiveEmailInbound("bob@demo.com", msg("ext@demo.com", "bob@demo.com", "External"));
        assertEquals(0, collector.events.size());  // not yet processed
        emailService.processPending();
        assertEquals(1, collector.events.size());
        assertEquals("Inbox", collector.events.get(0).get("folder"));
        assertEquals(1, collector.events.get(0).get("unread_count"));
    }

    @Test
    public void testNoNotificationForTheSendersSentCopy() {
        EventCollector collector = new EventCollector();
        emailService.notifications.subscribe("alice@demo.com", collector);
        emailService.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "S1"));
        assertEquals(0, collector.events.size());
    }

    @Test
    public void testUnsubscribeStopsEvents() {
        EventCollector collector = new EventCollector();
        emailService.notifications.subscribe("bob@demo.com", collector);
        emailService.notifications.unsubscribe("bob@demo.com", collector);
        emailService.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "S1"));
        assertEquals(0, collector.events.size());
    }

    // --- round-2 fixes (review findings) ---

    @Test
    public void testSearchFindsDraftsAddedDirectly() {
        // Review finding: v2 searches Drafts too, but only send/receive fed
        // the index. Any message in a searched folder must be found.
        EmailMessage draft = new EmailMessage("alice@demo.com", null, null, null,
                "draft hello", "draft body", null, null, null);
        emailService.getMailbox("alice@demo.com").addMessage("Drafts", draft);
        List<EmailMessage> results = emailService.searchMessages("alice@demo.com", "draft");
        assertEquals(1, results.size());
        assertEquals(draft.getMessageId(), results.get(0).getMessageId());
    }

    @Test
    public void testSearchReflectsDeletes() {
        Mailbox mailbox = emailService.getMailbox("alice@demo.com");
        EmailMessage draft = new EmailMessage("alice@demo.com", null, null, null,
                "note", "first wording", null, null, null);
        mailbox.addMessage("Drafts", draft);
        assertEquals(1, emailService.searchMessages("alice@demo.com", "first").size());

        // Moved to Trash: no longer in a searched folder, index entry dropped.
        mailbox.deleteMessage(draft.getMessageId());
        assertEquals(0, emailService.searchMessages("alice@demo.com", "first").size());
        assertEquals(0, emailService.searchIndex.partitionSize("alice@demo.com"));
    }

    @Test
    public void testRaisingSubscriberDoesNotBreakSendFanout() {
        EventCollector collector = new EventCollector();
        emailService.notifications.subscribe("bob@demo.com", event -> {
            throw new RuntimeException("subscriber down");
        });
        emailService.notifications.subscribe("bob@demo.com", collector);
        emailService.sendEmail("alice@demo.com",
                new EmailMessage("alice@demo.com", Arrays.asList("bob@demo.com", "carol@demo.com"),
                        null, null, "S", "b", null, null, null));

        // Both recipients got the mail; the healthy subscriber still got the event.
        assertEquals(1, emailService.getMailbox("bob@demo.com").getMessagesInFolder("Inbox").size());
        assertEquals(1, emailService.getMailbox("carol@demo.com").getMessagesInFolder("Inbox").size());
        assertEquals(1, collector.events.size());
        assertEquals(1, emailService.notifications.getListenerErrorCount());
    }

    @Test
    public void testRaisingSubscriberDoesNotDropQueuedMail() {
        emailService.notifications.subscribe("bob@demo.com", event -> {
            throw new RuntimeException("subscriber down");
        });
        emailService.receiveEmailInbound("bob@demo.com", msg("ext@demo.com", "bob@demo.com", "m0"));
        emailService.receiveEmailInbound("carol@demo.com", msg("ext@demo.com", "carol@demo.com", "m1"));

        // The whole batch is delivered despite the broken subscriber.
        assertEquals(2, emailService.processPending());
        assertEquals(1, emailService.getMailbox("bob@demo.com").getMessagesInFolder("Inbox").size());
        assertEquals(1, emailService.getMailbox("carol@demo.com").getMessagesInFolder("Inbox").size());
        assertEquals(0, emailService.ingestionQueue.depth());
        assertEquals(1, emailService.notifications.getListenerErrorCount());
    }

    @Test
    public void testFailedOffloadDoesNotBurnRateLimitSlot() {
        FakeClock clock = new FakeClock();
        EmailService service = rateLimitedService(clock, 1);
        service.objectStore.injectFailures(1);
        // Store down: the send fails closed and must NOT consume the slot.
        assertThrows(EmailService.ObjectStoreException.class,
            () -> service.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "lost")));
        // The retry goes through on the same quota...
        service.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "retried"));
        // ...and only now is the single slot consumed.
        assertThrows(RateLimitExceededException.class,
            () -> service.sendEmail("alice@demo.com", msg("alice@demo.com", "bob@demo.com", "over")));
        assertEquals(1, service.getMailbox("bob@demo.com").getMessagesInFolder("Inbox").size());
    }

    /** Delivery failure injection: subclass overrides receiveEmail, the
     * Java equivalent of the Python suite's monkeypatch. */
    private static class FlakyService extends EmailService {
        FlakyService() {
            super(null);
        }
        @Override
        public void receiveEmail(String recipientId, EmailMessage message) {
            if (recipientId.equals("bad@demo.com")) {
                throw new RuntimeException("delivery boom");
            }
            super.receiveEmail(recipientId, message);
        }
    }

    @Test
    public void testInboundWorkerRetriesThenDeadLetters() {
        EmailService service = new FlakyService();
        service.receiveEmailInbound("bad@demo.com", msg("ext@demo.com", "bad@demo.com", "bad"));
        service.receiveEmailInbound("carol@demo.com", msg("ext@demo.com", "carol@demo.com", "good"));

        // No head-of-line blocking: the healthy entry delivers in the same pass.
        assertEquals(1, service.processPending());
        assertEquals(1, service.getMailbox("carol@demo.com").getMessagesInFolder("Inbox").size());
        assertEquals(1, service.ingestionQueue.depth());  // bad one requeued

        // Attempts 2 and 3 fail too; then it dead-letters and the queue drains.
        service.processPending();
        service.processPending();
        assertEquals(0, service.ingestionQueue.depth());
        assertEquals(1, service.deadLetters.size());
        assertEquals("bad@demo.com", service.deadLetters.get(0).getRecipientId());
    }

    @Test
    public void testInboundWorkerSuccessClearsAttemptCounter() {
        EmailService service = new EmailService(null) {
            private boolean fail = true;
            @Override
            public void receiveEmail(String recipientId, EmailMessage message) {
                if (fail) {
                    fail = false;
                    throw new RuntimeException("transient");
                }
                super.receiveEmail(recipientId, message);
            }
        };
        service.receiveEmailInbound("bob@demo.com", msg("ext@demo.com", "bob@demo.com", "retry me"));
        assertEquals(0, service.processPending());
        assertEquals(1, service.processPending());
        assertEquals(0, service.deadLetters.size());
        assertEquals(1, service.getMailbox("bob@demo.com").getMessagesInFolder("Inbox").size());
    }
}

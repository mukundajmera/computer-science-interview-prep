package v3_optimized;

/**
 * v3-optimized email service.
 *
 * Same public API as v2-extended (fail-closed async ingestion, per-sender
 * rate limiting, order-independent threading - all preserved), plus three
 * optimizations the docs name:
 *
 * 1. Per-user partitioned search index (PITFALLS #2): a query touches only
 *    the searching user's partition, never a global index. The match
 *    predicate and result order are exactly v2's.
 * 2. Real-time new-mail notifications (FOLLOW-UPS #1): a pub/sub
 *    NotificationService publishes {type: NEW_MAIL, folder, unread_count}
 *    to a user's listeners the moment a delivery lands, so clients never
 *    poll.
 * 3. Body offload to object storage (PITFALLS #4): raw bodies are written
 *    to an ObjectStore and messages carry only a bodyRef, so a message
 *    with N recipients has ONE physical body however many mailbox copies
 *    exist (the "50 recipients, 50 copies?" probe). getBody() lazy-loads
 *    on first access. Inbound ingestion offloads BEFORE enqueuing and
 *    fails closed (transient 4xx) if the store is down; if the queue is
 *    down after a successful offload the orphaned bytes are reclaimed by
 *    the store's lifecycle policy (stated limitation).
 *
 * Two hardening changes over v2's pipeline:
 * - The rate limiter checks quota WITHOUT consuming a slot before the body
 *   offload, and records the send only after the offload succeeded, so a
 *   fail-closed store outage never burns a sender's quota.
 * - The async worker delivers each queued entry independently: a failing
 *   delivery is requeued (held in memory if the queue itself is down) and
 *   dead-lettered after maxInboundAttempts (default 3), so one bad
 *   message can neither block nor silently drop the rest of a batch.
 */

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

public class EmailService {

    public static class RateLimitExceededException extends RuntimeException {
        public RateLimitExceededException(String message) { super(message); }
    }

    static class QueueUnavailableException extends RuntimeException {
        QueueUnavailableException(String message) { super(message); }
    }

    public static class ObjectStoreException extends RuntimeException {
        public ObjectStoreException(String message) { super(message); }
    }

    /** Simulated object store for raw bodies (v3 item 3), with an outage
     * injection hook. Mirrors S3-style put/get semantics. */
    public static class ObjectStore {
        private final Map<String, String> objects = new ConcurrentHashMap<>();
        private int failNext = 0;
        private int putCount = 0;

        public synchronized void injectFailures(int count) {
            this.failNext = count;
        }

        public synchronized String put(String body) {
            if (failNext > 0) {
                failNext--;
                throw new ObjectStoreException("simulated object store outage");
            }
            String ref = "obj-" + UUID.randomUUID();
            objects.put(ref, body);
            putCount++;
            return ref;
        }

        public String get(String ref) {
            String body = objects.get(ref);
            if (body == null) {
                throw new IllegalArgumentException("object not found: " + ref);
            }
            return body;
        }

        public synchronized int getPutCount() {
            return putCount;
        }
    }

    /** Pub/sub stand-in (v3 item 2): subscribers receive a small NEW_MAIL
     * payload the moment a message lands, so clients never poll. Subscribers
     * are isolated: a raising listener is counted and skipped, never
     * blocking delivery or other listeners (at-most-once push). */
    public static class NotificationService {
        private final Map<String, List<Consumer<Map<String, Object>>>> subscribers = new ConcurrentHashMap<>();
        private int listenerErrorCount = 0;

        public void subscribe(String userId, Consumer<Map<String, Object>> listener) {
            subscribers.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>()).add(listener);
        }

        public void unsubscribe(String userId, Consumer<Map<String, Object>> listener) {
            List<Consumer<Map<String, Object>>> listeners = subscribers.get(userId);
            if (listeners != null) {
                listeners.remove(listener);
            }
        }

        public synchronized int getListenerErrorCount() {
            return listenerErrorCount;
        }

        public synchronized void publish(String userId, Map<String, Object> event) {
            for (Consumer<Map<String, Object>> listener : subscribers.getOrDefault(userId, new ArrayList<>())) {
                try {
                    listener.accept(event);
                } catch (RuntimeException e) {
                    listenerErrorCount++;
                }
            }
        }
    }

    /** Search partitioned by user_id (v3 item 1): each user's searchable
     * documents form an independent partition. The match predicate is
     * exactly v2's (case-insensitive substring over subject/body/sender). */
    public static class PerUserSearchIndex {
        static class Doc {
            final String subject;
            final String body;
            final String sender;
            Doc(String subject, String body, String sender) {
                this.subject = subject;
                this.body = body;
                this.sender = sender;
            }
        }

        private final Map<String, Map<String, Doc>> partitions = new ConcurrentHashMap<>();

        public void indexMessage(String userId, EmailMessage message) {
            // peekBody: indexing must not re-materialize an offloaded body
            // into the metadata copy.
            partitions.computeIfAbsent(userId, k -> new ConcurrentHashMap<>())
                .put(message.getMessageId(),
                     new Doc(message.getSubject(), message.peekBody(), message.getSender()));
        }

        public Set<String> matchingIds(String userId, String lowerQuery) {
            Set<String> out = new HashSet<>();
            for (Map.Entry<String, Doc> entry : partitions.getOrDefault(userId, new HashMap<>()).entrySet()) {
                Doc doc = entry.getValue();
                if (doc.subject.toLowerCase().contains(lowerQuery)
                        || doc.body.toLowerCase().contains(lowerQuery)
                        || doc.sender.toLowerCase().contains(lowerQuery)) {
                    out.add(entry.getKey());
                }
            }
            return out;
        }

        public int partitionSize(String userId) {
            return partitions.getOrDefault(userId, new HashMap<>()).size();
        }

        public int partitionCount() {
            return partitions.size();
        }

        /** Refreshes the user's partition against the messages currently in
         * the searched folders: indexes new or edited messages (exact v2
         * semantics for direct Drafts adds and body edits) and drops entries
         * for messages no longer searchable (deleted/trashed), keeping the
         * partition bounded and never stale. */
        public void reconcile(String userId, List<EmailMessage> searchableMessages) {
            Map<String, Doc> partition = partitions.computeIfAbsent(userId, k -> new ConcurrentHashMap<>());
            Set<String> liveIds = new HashSet<>();
            for (EmailMessage message : searchableMessages) {
                liveIds.add(message.getMessageId());
                Doc doc = partition.get(message.getMessageId());
                String body = message.peekBody();
                if (doc == null || !doc.subject.equals(message.getSubject())
                        || !doc.body.equals(body) || !doc.sender.equals(message.getSender())) {
                    indexMessage(userId, message);
                }
            }
            partition.keySet().removeIf(id -> !liveIds.contains(id));
        }
    }

    /** Simulated durable queue between the inbound SMTP worker and the
     * async processing pipeline, with an outage injection hook (v2 item 1). */
    public static class IngestionQueue {
        public static class Entry {
            private final String recipientId;
            private final EmailMessage message;
            Entry(String recipientId, EmailMessage message) {
                this.recipientId = recipientId;
                this.message = message;
            }
            public String getRecipientId() { return recipientId; }
            public EmailMessage getMessage() { return message; }
        }

        private final List<Entry> entries = new ArrayList<>();
        private int failNext = 0;

        public synchronized void injectFailures(int count) {
            this.failNext = count;
        }

        public synchronized void enqueue(String recipientId, EmailMessage message) {
            if (failNext > 0) {
                failNext--;
                throw new QueueUnavailableException("simulated queue outage");
            }
            entries.add(new Entry(recipientId, message));
        }

        synchronized List<Entry> drain() {
            List<Entry> out = new ArrayList<>(entries);
            entries.clear();
            return out;
        }

        public synchronized int depth() {
            return entries.size();
        }
    }

    private final Map<String, Mailbox> userMailboxes;
    private final List<String> spamKeywords;
    private final Integer maxSendsPerWindow;
    private final long rateWindowMillis;
    private final LongSupplier clockMillis;
    private final Map<String, List<Long>> sendTimestamps;
    public final IngestionQueue ingestionQueue;
    public final ObjectStore objectStore;
    public final NotificationService notifications;
    public final PerUserSearchIndex searchIndex;
    public int maxInboundAttempts = 3;
    private final Map<String, Integer> inboundAttempts = new HashMap<>();
    public final List<IngestionQueue.Entry> deadLetters = new ArrayList<>();
    private List<IngestionQueue.Entry> heldForRetry = new ArrayList<>();

    public EmailService(List<String> spamKeywords) {
        this(spamKeywords, null, 60_000L, System::currentTimeMillis,
             new IngestionQueue(), new ObjectStore(), new NotificationService(), new PerUserSearchIndex());
    }

    public EmailService(List<String> spamKeywords, Integer maxSendsPerWindow, long rateWindowMillis,
                        LongSupplier clockMillis, IngestionQueue ingestionQueue,
                        ObjectStore objectStore, NotificationService notifications,
                        PerUserSearchIndex searchIndex) {
        if (maxSendsPerWindow != null && maxSendsPerWindow < 1) {
            throw new IllegalArgumentException("maxSendsPerWindow must be positive or null");
        }
        if (rateWindowMillis <= 0) {
            throw new IllegalArgumentException("rateWindowMillis must be positive");
        }
        if (clockMillis == null || ingestionQueue == null || objectStore == null
                || notifications == null || searchIndex == null) {
            throw new IllegalArgumentException("collaborators must not be null");
        }
        this.userMailboxes = new ConcurrentHashMap<>();
        this.spamKeywords = spamKeywords == null ? new ArrayList<>() : new ArrayList<>(spamKeywords);
        this.maxSendsPerWindow = maxSendsPerWindow;
        this.rateWindowMillis = rateWindowMillis;
        this.clockMillis = clockMillis;
        this.sendTimestamps = new HashMap<>();
        this.ingestionQueue = ingestionQueue;
        this.objectStore = objectStore;
        this.notifications = notifications;
        this.searchIndex = searchIndex;
    }

    public Mailbox getMailbox(String userId) {
        return userMailboxes.computeIfAbsent(userId, Mailbox::new);
    }

    // --- v3 item 3: body offload ---

    /** Stores the body once and points the message at it. Copies made
     * after this call carry the same bodyRef (one physical copy);
     * messages already offloaded are skipped. Throws ObjectStoreException
     * on outage - callers fail closed before anything is delivered. */
    private void offloadBody(EmailMessage message) {
        if (message.getBodyRef() != null) {
            return;
        }
        String bodyRef = objectStore.put(message.peekBody());
        message.offloadBodyTo(objectStore, bodyRef);
    }

    // --- outbound path (v2 protocol + offload, indexing, notification) ---

    /** Throws RateLimitExceededException when over quota WITHOUT consuming
     * a slot. sendEmail checks before the offload so a rejected send costs
     * nothing, and records only after the offload succeeded, so a failed
     * offload (store outage, fail-closed) never burns a quota slot. */
    private synchronized void checkRateLimitWithoutConsuming(String senderId) {
        if (maxSendsPerWindow == null) {
            return;
        }
        long now = clockMillis.getAsLong();
        long windowStart = now - rateWindowMillis;
        List<Long> timestamps = sendTimestamps.getOrDefault(senderId, new ArrayList<>());
        timestamps.removeIf(t -> t <= windowStart);
        sendTimestamps.put(senderId, timestamps);
        if (timestamps.size() >= maxSendsPerWindow) {
            throw new RateLimitExceededException(
                "sender " + senderId + " exceeded " + maxSendsPerWindow + " sends per " + rateWindowMillis + "ms window");
        }
    }

    private synchronized void recordSend(String senderId) {
        if (maxSendsPerWindow == null) {
            return;
        }
        sendTimestamps.computeIfAbsent(senderId, k -> new ArrayList<>()).add(clockMillis.getAsLong());
    }

    public void sendEmail(String senderId, EmailMessage message) {
        // Check quota WITHOUT consuming it first: a send that fails later
        // (store outage) must not burn a slot.
        checkRateLimitWithoutConsuming(senderId);
        // ObjectStoreException propagates: nothing is delivered (fail closed).
        offloadBody(message);
        recordSend(senderId);

        EmailMessage senderCopy = new EmailMessage(message);
        senderCopy.markAsRead();

        Mailbox senderMailbox = getMailbox(senderId);
        senderMailbox.addMessage("Sent", senderCopy);
        searchIndex.indexMessage(senderId, senderCopy);

        Set<String> allRecipients = new HashSet<>();
        allRecipients.addAll(message.getToRecipients());
        allRecipients.addAll(message.getCcRecipients());
        allRecipients.addAll(message.getBccRecipients());

        for (String recipientId : allRecipients) {
            EmailMessage recipientCopy = new EmailMessage(message);
            receiveEmail(recipientId, recipientCopy);
        }
    }

    // --- inbound paths ---

    /** Direct internal delivery (v1 parity, used by sendEmail). */
    public void receiveEmail(String recipientId, EmailMessage message) {
        offloadBody(message);
        Mailbox recipientMailbox = getMailbox(recipientId);

        if (isSpam(message)) {
            recipientMailbox.addMessage("Spam", message);
        } else {
            recipientMailbox.addMessage("Inbox", message);
        }
        searchIndex.indexMessage(recipientId, message);
        // v3 item 2: notify the moment the delivery pipeline writes.
        String folder = recipientMailbox.getFolderOf(message.getMessageId());
        Map<String, Object> event = new HashMap<>();
        event.put("type", "NEW_MAIL");
        event.put("folder", folder);
        event.put("unread_count", recipientMailbox.getUnreadCount(folder));
        notifications.publish(recipientId, event);
    }

    /** External SMTP ingestion (v2 item 1 + v3 item 3). The payload lands
     * in the object store BEFORE the pointer is enqueued, and the worker
     * fails closed (transient 4xx, nothing accepted) if either the store
     * or the queue is unavailable; the sending MTA retries. */
    public boolean receiveEmailInbound(String recipientId, EmailMessage message) {
        try {
            offloadBody(message);
        } catch (ObjectStoreException e) {
            return false;
        }
        try {
            ingestionQueue.enqueue(recipientId, message);
            return true;
        } catch (QueueUnavailableException e) {
            return false;
        }
    }

    /** Async worker: like v2, but a failing delivery no longer loses the
     * rest of the drained batch. Each entry is delivered independently; a
     * failure is requeued (held in memory when the queue itself is down -
     * the message was already accepted with a 250 OK, so it must not be
     * dropped) and dead-lettered after maxInboundAttempts (default 3). */
    public int processPending() {
        if (!heldForRetry.isEmpty()) {
            List<IngestionQueue.Entry> stillHeld = new ArrayList<>();
            for (IngestionQueue.Entry entry : heldForRetry) {
                try {
                    ingestionQueue.enqueue(entry.recipientId, entry.message);
                } catch (QueueUnavailableException e) {
                    stillHeld.add(entry);
                }
            }
            heldForRetry = stillHeld;
        }
        int delivered = 0;
        for (IngestionQueue.Entry entry : ingestionQueue.drain()) {
            try {
                receiveEmail(entry.recipientId, entry.message);
                delivered++;
                inboundAttempts.remove(entry.message.getMessageId());
            } catch (RuntimeException e) {
                int attempts = inboundAttempts.getOrDefault(entry.message.getMessageId(), 0) + 1;
                inboundAttempts.put(entry.message.getMessageId(), attempts);
                if (attempts >= maxInboundAttempts) {
                    deadLetters.add(entry);
                } else {
                    try {
                        ingestionQueue.enqueue(entry.recipientId, entry.message);
                    } catch (QueueUnavailableException queueDown) {
                        heldForRetry.add(entry);
                    }
                }
            }
        }
        return delivered;
    }

    // --- classification, search, threading ---

    /** Same predicate as v1/v2, but classification reads an offloaded body
     * through peekBody() so the pipeline does not re-materialize it into
     * the metadata copy. */
    private boolean isSpam(EmailMessage message) {
        String body = message.peekBody().toLowerCase();
        String subject = message.getSubject().toLowerCase();

        for (String keyword : spamKeywords) {
            if (body.contains(keyword.toLowerCase()) || subject.contains(keyword.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    /** v3 item 1: only the searching user's partition is consulted. v2
     * semantics exactly: any message in Inbox/Sent/Drafts matches, however
     * it got there (send, delivery, or a direct Drafts add). The partition
     * is reconciled lazily at search time, so unindexed, edited or deleted
     * messages are all reflected. */
    public List<EmailMessage> searchMessages(String userId, String query) {
        Mailbox mailbox = getMailbox(userId);
        List<EmailMessage> searchable = new ArrayList<>();
        for (String folder : new String[]{"Inbox", "Sent", "Drafts"}) {
            searchable.addAll(mailbox.getMessagesInFolder(folder));
        }
        searchIndex.reconcile(userId, searchable);
        Set<String> matchingIds = searchIndex.matchingIds(userId, query.toLowerCase());
        List<EmailMessage> results = new ArrayList<>();
        for (EmailMessage msg : searchable) {
            if (matchingIds.contains(msg.getMessageId())) {
                results.add(msg);
            }
        }
        return results;
    }

    public List<List<EmailMessage>> getConversationsInFolder(String userId, String folderName) {
        Mailbox mailbox = getMailbox(userId);
        List<EmailMessage> folderMessages = mailbox.getMessagesInFolder(folderName);
        return ThreadAggregator.groupMessagesIntoThreads(folderMessages);
    }
}

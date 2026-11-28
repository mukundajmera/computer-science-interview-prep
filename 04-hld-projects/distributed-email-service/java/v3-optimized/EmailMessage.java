package v3_optimized;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * v3-optimized message: the body can be offloaded to the object store
 * (PITFALLS #4), in which case this instance keeps only bodyRef and
 * getBody() lazy-loads (and caches) the content on first access.
 * peekBody() returns the text WITHOUT caching it on this instance, so
 * pipeline reads (spam classification, search indexing) never
 * re-materialize an offloaded body into the metadata copy.
 *
 * v3 EmailMessage is standalone rather than extending v2's, whose body
 * field is final; otherwise every field mirrors v2_extended.EmailMessage.
 */
public class EmailMessage {
    private final String messageId;
    private final String sender;
    private final List<String> toRecipients;
    private final List<String> ccRecipients;
    private final List<String> bccRecipients;
    private final String subject;
    private String body;  // inline cache; null once offloaded until first read
    private String bodyRef;
    private EmailService.ObjectStore objectStore;
    private final List<String> attachmentReferences;
    private final String inReplyTo;
    private final List<String> references;
    private Instant timestamp;
    private boolean isRead;

    public EmailMessage(String sender, List<String> toRecipients, List<String> ccRecipients, List<String> bccRecipients,
                        String subject, String body, List<String> attachmentReferences,
                        String inReplyTo, List<String> references) {
        this.messageId = UUID.randomUUID() + "@distributed-email-service.com";
        this.sender = sender;
        this.toRecipients = toRecipients == null ? new ArrayList<>() : new ArrayList<>(toRecipients);
        this.ccRecipients = ccRecipients == null ? new ArrayList<>() : new ArrayList<>(ccRecipients);
        this.bccRecipients = bccRecipients == null ? new ArrayList<>() : new ArrayList<>(bccRecipients);
        this.subject = subject;
        this.body = body == null ? "" : body;
        this.bodyRef = null;
        this.objectStore = null;
        this.attachmentReferences = attachmentReferences == null ? new ArrayList<>() : new ArrayList<>(attachmentReferences);
        this.inReplyTo = inReplyTo;
        this.references = references == null ? new ArrayList<>() : new ArrayList<>(references);
        this.timestamp = Instant.now();
        this.isRead = false;
    }

    /** Copy constructor (v2's deep-copy role). Copies share the object
     * store and the bodyRef: one physical body per message, however many
     * copies. An offloaded body is NOT copied into the new instance. */
    public EmailMessage(EmailMessage other) {
        this.messageId = other.messageId;
        this.sender = other.sender;
        this.toRecipients = new ArrayList<>(other.toRecipients);
        this.ccRecipients = new ArrayList<>(other.ccRecipients);
        this.bccRecipients = new ArrayList<>(other.bccRecipients);
        this.subject = other.subject;
        this.body = other.bodyRef == null ? other.body : null;
        this.bodyRef = other.bodyRef;
        this.objectStore = other.objectStore;
        this.attachmentReferences = new ArrayList<>(other.attachmentReferences);
        this.inReplyTo = other.inReplyTo;
        this.references = new ArrayList<>(other.references);
        this.timestamp = other.timestamp;
        this.isRead = other.isRead;
    }

    public String getMessageId() { return messageId; }
    public String getSender() { return sender; }
    public List<String> getToRecipients() { return Collections.unmodifiableList(toRecipients); }
    public List<String> getCcRecipients() { return Collections.unmodifiableList(ccRecipients); }
    public List<String> getBccRecipients() { return Collections.unmodifiableList(bccRecipients); }
    public String getSubject() { return subject; }

    /** Lazy-loads (and caches) the body from the object store when it was
     * offloaded; identical read semantics to v2. */
    public String getBody() {
        if (body == null) {
            body = objectStore.get(bodyRef);
        }
        return body;
    }

    /** Body text WITHOUT caching it on this instance: indexing and
     * classification read through here so an offloaded body is not
     * re-materialized into the metadata copy. */
    public String peekBody() {
        if (body != null) {
            return body;
        }
        if (bodyRef != null) {
            return objectStore.get(bodyRef);
        }
        return "";
    }

    public String getBodyRef() { return bodyRef; }

    /** Points this message at an already-stored body and drops the inline
     * copy. */
    public void offloadBodyTo(EmailService.ObjectStore store, String ref) {
        this.objectStore = store;
        this.bodyRef = ref;
        this.body = null;
    }

    public List<String> getAttachmentReferences() { return Collections.unmodifiableList(attachmentReferences); }
    public String getInReplyTo() { return inReplyTo; }
    public List<String> getReferences() { return Collections.unmodifiableList(references); }
    public Instant getTimestamp() { return timestamp; }

    /** Test hook: lets threading tests control arrival order deterministically. */
    public void overrideTimestampForTesting(Instant ts) { this.timestamp = ts; }

    public boolean isRead() { return isRead; }
    public void markAsRead() { this.isRead = true; }
    public void markAsUnread() { this.isRead = false; }
}

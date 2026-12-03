/**
 * State Pattern - v3 document workflow tests without external test dependencies.
 */
import java.util.Arrays;
import java.util.Collections;

public class DocumentWorkflowV3Test {
    public static void main(String[] args) {
        requiresApprovalBeforePublish();
        publishedCanArchiveButNotEdit();
        editingInReviewClearsApprovals();
        auditLogAndGuards();
        System.out.println("DocumentWorkflowV3Test: all passed");
    }

    private static void requiresApprovalBeforePublish() {
        final DocumentWorkflow doc = new DocumentWorkflow("design-doc");
        doc.submitForReview("alice");
        String message = errorOf(new Runnable() { public void run() { doc.publish("alice"); } });
        check(message.contains("approval"), "approval message: " + message);
        check("IN_REVIEW".equals(doc.getStatus()), "still in review");
        doc.approve("lead");
        doc.publish("alice");
        check("PUBLISHED".equals(doc.getStatus()), "published");
        check(doc.getApprovals().equals(Collections.singletonList("lead")), "approvals");
        check("alice".equals(doc.getPublishedBy()), "publisher");
    }

    private static void publishedCanArchiveButNotEdit() {
        final DocumentWorkflow doc = new DocumentWorkflow("api-contract");
        doc.edit("initial content");
        doc.submitForReview("alice");
        doc.approve("lead");
        doc.publish("alice");
        String message = errorOf(new Runnable() { public void run() { doc.edit("rewrite"); } });
        check(message.contains("published"), "edit message: " + message);
        check("initial content".equals(doc.getContent()), "content unchanged");
        doc.archive("superseded");
        check("ARCHIVED".equals(doc.getStatus()), "archived");
        check("superseded".equals(doc.getArchiveReason()), "reason");
    }

    private static void editingInReviewClearsApprovals() {
        final DocumentWorkflow doc = new DocumentWorkflow("d");
        doc.submitForReview("alice");
        doc.approve("lead");
        doc.approve("lead");
        check(doc.getApprovals().size() == 1, "duplicate approval ignored");
        doc.edit("new text");
        check(doc.getApprovals().isEmpty(), "edit clears approvals");
        errorOf(new Runnable() { public void run() { doc.publish("alice"); } });
    }

    private static void auditLogAndGuards() {
        final DocumentWorkflow doc = new DocumentWorkflow("e");
        check(errorOf(new Runnable() { public void run() { doc.publish("a"); } }).contains("Cannot publish"), "draft publish");
        check(errorOf(new Runnable() { public void run() { doc.approve("l"); } }).contains("Cannot approve"), "draft approve");
        doc.submitForReview("alice");
        doc.approve("lead");
        doc.publish("alice");
        doc.archive("old");
        check(errorOf(new Runnable() { public void run() { doc.archive("again"); } }).contains("Cannot archive"), "archive twice");
        check(doc.getAuditLog().equals(Arrays.asList("DRAFT", "IN_REVIEW", "PUBLISHED", "ARCHIVED")), "audit log");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static String errorOf(Runnable action) {
        try {
            action.run();
        } catch (IllegalStateException e) {
            return e.getMessage();
        }
        throw new AssertionError("expected IllegalStateException");
    }
}

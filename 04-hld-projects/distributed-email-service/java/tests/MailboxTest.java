package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class MailboxTest {

    @Test
    void testAddAndRetrieveMessage() {
        Mailbox mailbox = new Mailbox("user1");
        EmailMessage msg = new EmailMessage("sender", null, null, null, "subject", "body", null, null, null);
        mailbox.addMessage("Inbox", msg);
        
        List<EmailMessage> inbox = mailbox.getMessagesInFolder("Inbox");
        Assertions.assertEquals(1, inbox.size());
        Assertions.assertEquals(msg.getMessageId(), inbox.get(0).getMessageId());
    }

    @Test
    void testMoveMessageSuccess() {
        Mailbox mailbox = new Mailbox("user1");
        EmailMessage msg = new EmailMessage("sender", null, null, null, "subject", "body", null, null, null);
        mailbox.addMessage("Inbox", msg);
        
        boolean moved = mailbox.moveMessage(msg.getMessageId(), "Sent");
        Assertions.assertTrue(moved);
        Assertions.assertEquals(0, mailbox.getMessagesInFolder("Inbox").size());
        Assertions.assertEquals(1, mailbox.getMessagesInFolder("Sent").size());
    }

    @Test
    void testMoveNonExistentMessageReturnsFalse() {
        Mailbox mailbox = new Mailbox("user1");
        boolean moved = mailbox.moveMessage("non-existent-id", "Sent");
        Assertions.assertFalse(moved);
    }

    @Test
    void testUnreadCount() {
        Mailbox mailbox = new Mailbox("user1");
        EmailMessage msg = new EmailMessage("sender", null, null, null, "subject", "body", null, null, null);
        mailbox.addMessage("Inbox", msg);
        
        Assertions.assertEquals(1, mailbox.getUnreadCount("Inbox"));
        
        msg.markAsRead();
        Assertions.assertEquals(0, mailbox.getUnreadCount("Inbox"));
    }
}

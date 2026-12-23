package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class EmailMessageTest {

    @Test
    public void testEmailMessageCreationAndGetters() {
        List<String> to = new ArrayList<>();
        to.add("recipient@example.com");
        EmailMessage msg = new EmailMessage("sender@example.com", to, null, null, "Hello", "Body content", null, null, null);

        Assertions.assertEquals("sender@example.com", msg.getSender());
        Assertions.assertEquals("Hello", msg.getSubject());
        Assertions.assertEquals("Body content", msg.getBody());
        Assertions.assertEquals(1, msg.getToRecipients().size());
        Assertions.assertEquals(0, msg.getCcRecipients().size());
    }

    @Test
    public void testEmailMessageEdgeCases() {
        // Test with null collections and null body
        EmailMessage msg = new EmailMessage("sender@example.com", null, null, null, "Subject", null, null, null, null);

        Assertions.assertEquals("", msg.getBody());
        Assertions.assertNotNull(msg.getToRecipients());
        Assertions.assertEquals(0, msg.getToRecipients().size());
        Assertions.assertFalse(msg.isRead());
    }

    @Test
    public void testOffloadBodyThrowsExceptionOnNullStore() {
        EmailMessage msg = new EmailMessage("sender@example.com", null, null, null, "Subject", "Body", null, null, null);
        
        // The class does not have a specific validation method for offloadBodyTo, 
        // but calling getBody() after offloading to a null store should trigger a NullPointerException
        msg.offloadBodyTo(null, "some-ref");
        
        Assertions.assertThrows(NullPointerException.class, () -> {
            msg.getBody();
        });
    }
}

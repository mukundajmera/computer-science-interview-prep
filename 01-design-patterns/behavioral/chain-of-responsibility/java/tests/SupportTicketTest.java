package chainofresponsibility.v1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class SupportTicketTest {

    @Test
    public void testSupportTicketInitialization() {
        String issue = "Test issue";
        int severity = 1;
        SupportTicket ticket = new SupportTicket(issue, severity);
        
        Assertions.assertEquals(issue, ticket.getIssue());
        Assertions.assertEquals(severity, ticket.getSeverity());
    }

    @Test
    public void testSupportTicketWithZeroSeverity() {
        // Testing boundary/edge case for severity
        SupportTicket ticket = new SupportTicket("Minor issue", 0);
        
        Assertions.assertEquals(0, ticket.getSeverity());
        Assertions.assertEquals("Minor issue", ticket.getIssue());
    }

    @Test
    public void testSupportTicketRejectsNullIssue() {
        // Testing error case where constructor should throw NullPointerException
        Assertions.assertThrows(NullPointerException.class, () -> {
            new SupportTicket(null, 1);
        });
    }
}

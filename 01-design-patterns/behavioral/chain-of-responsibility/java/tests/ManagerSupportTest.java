package chainofresponsibility.v1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class ManagerSupportTest {

    @Test
    public void testManagerHandlesHighSeverityTicket() {
        ManagerSupport manager = new ManagerSupport();
        SupportTicket ticket = new SupportTicket("Critical failure", 4);
        
        // Manager handles severity >= 4
        Assertions.assertTrue(manager.canHandle(ticket), "Manager should handle severity 4");
    }

    @Test
    public void testManagerRejectsLowSeverityTicket() {
        ManagerSupport manager = new ManagerSupport();
        SupportTicket ticket = new SupportTicket("Minor issue", 3);
        
        // Manager should not handle severity < 4
        Assertions.assertFalse(manager.canHandle(ticket), "Manager should not handle severity 3");
    }

    @Test
    public void testManagerHandlesExtremeSeverityTicket() {
        ManagerSupport manager = new ManagerSupport();
        SupportTicket ticket = new SupportTicket("Extreme emergency", 999);
        
        // Manager should handle very high severity
        Assertions.assertTrue(manager.canHandle(ticket), "Manager should handle severity 999");
    }
}

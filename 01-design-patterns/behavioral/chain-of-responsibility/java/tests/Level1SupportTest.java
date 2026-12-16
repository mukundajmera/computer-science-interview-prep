package chainofresponsibility.v1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class Level1SupportTest {

    @Test
    public void testLevel1HandlesSeverityTwo() {
        Level1Support handler = new Level1Support();
        SupportTicket ticket = new SupportTicket("Login issue", 2);
        
        // Level1Support handles severity 2
        Assertions.assertTrue(handler.canHandle(ticket), "Level1Support should handle severity 2");
    }

    @Test
    public void testLevel1RejectsSeverityOne() {
        Level1Support handler = new Level1Support();
        SupportTicket ticket = new SupportTicket("FAQ issue", 1);
        
        // Level1Support does not handle severity 1
        Assertions.assertFalse(handler.canHandle(ticket), "Level1Support should not handle severity 1");
    }

    @Test
    public void testLevel1RejectsZeroSeverity() {
        Level1Support handler = new Level1Support();
        SupportTicket ticket = new SupportTicket("Invalid issue", 0);
        
        // Level1Support only handles severity 2
        Assertions.assertFalse(handler.canHandle(ticket), "Level1Support should not handle severity 0");
    }
}

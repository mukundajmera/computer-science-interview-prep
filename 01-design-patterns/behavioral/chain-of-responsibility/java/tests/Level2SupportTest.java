package chainofresponsibility.v1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class Level2SupportTest {

    @Test
    public void testCanHandleSeverityThree() {
        Level2Support handler = new Level2Support();
        SupportTicket ticket = new SupportTicket("System bug", 3);
        
        Assertions.assertTrue(handler.canHandle(ticket), "Level2Support should handle severity 3");
    }

    @Test
    public void testCannotHandleSeverityTwo() {
        Level2Support handler = new Level2Support();
        SupportTicket ticket = new SupportTicket("Login issue", 2);
        
        Assertions.assertFalse(handler.canHandle(ticket), "Level2Support should not handle severity 2");
    }

    @Test
    public void testHandleThrowsExceptionOnNullTicket() {
        Level2Support handler = new Level2Support();
        
        Assertions.assertThrows(NullPointerException.class, () -> {
            handler.handle(null);
        }, "Handling a null ticket should throw a NullPointerException");
    }
}

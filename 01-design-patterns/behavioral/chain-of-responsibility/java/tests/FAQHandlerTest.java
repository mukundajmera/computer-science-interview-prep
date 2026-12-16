package chainofresponsibility.v1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class FAQHandlerTest {

    @Test
    public void testCanHandleSeverityOne() {
        FAQHandler handler = new FAQHandler();
        SupportTicket ticket = new SupportTicket("Simple issue", 1);
        Assertions.assertTrue(handler.canHandle(ticket), "FAQHandler should handle severity 1");
    }

    @Test
    public void testCannotHandleSeverityTwo() {
        FAQHandler handler = new FAQHandler();
        SupportTicket ticket = new SupportTicket("Complex issue", 2);
        Assertions.assertFalse(handler.canHandle(ticket), "FAQHandler should not handle severity 2");
    }

    @Test
    public void testHandleThrowsExceptionOnNullTicket() {
        FAQHandler handler = new FAQHandler();
        Assertions.assertThrows(NullPointerException.class, () -> {
            handler.handle(null);
        }, "Handler should throw NullPointerException when ticket is null");
    }
}

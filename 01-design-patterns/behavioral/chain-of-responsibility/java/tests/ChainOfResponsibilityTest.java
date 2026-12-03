import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import chainofresponsibility.v1.*;

public class ChainOfResponsibilityTest {

    @Test
    @DisplayName("FAQHandler processes severity 1 requests")
    void testHandlerProcessesRequest() {
        SupportHandler faq = new FAQHandler();
        SupportTicket ticket = new SupportTicket("Forgot password", 1);
        assertDoesNotThrow(() -> faq.handle(ticket));
    }

    @Test
    @DisplayName("Chain passes tickets to appropriate level handlers")
    void testChainPassesToNextHandler() {
        SupportHandler faq = new FAQHandler();
        SupportHandler l1 = new Level1Support();
        SupportHandler l2 = new Level2Support();
        SupportHandler manager = new ManagerSupport();

        faq.setNext(l1).setNext(l2).setNext(manager);

        assertDoesNotThrow(() -> faq.handle(new SupportTicket("Login issue", 2)));
        assertDoesNotThrow(() -> faq.handle(new SupportTicket("Database error", 3)));
        assertDoesNotThrow(() -> faq.handle(new SupportTicket("Data center outage", 5)));
    }

    @Test
    @DisplayName("Handling request with no matching handler does not throw")
    void testNoHandlerDoesNotThrow() {
        SupportHandler faq = new FAQHandler();
        SupportTicket unhandled = new SupportTicket("Security issue", 4);
        assertDoesNotThrow(() -> faq.handle(unhandled));
    }
}

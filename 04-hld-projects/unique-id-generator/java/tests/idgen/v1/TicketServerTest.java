package idgen.v1;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class TicketServerTest {

    @Test
    public void testFirstIdIsOne() {
        assertEquals(1, new TicketServer().nextId());
    }

    @Test
    public void testIdsIncrementByOne() {
        TicketServer server = new TicketServer();
        assertEquals(1, server.nextId());
        assertEquals(2, server.nextId());
        assertEquals(3, server.nextId());
    }

    @Test
    public void testMonotonicAcrossMany() {
        TicketServer server = new TicketServer();
        long prev = 0;
        for (int i = 0; i < 100; i++) {
            long id = server.nextId();
            assertTrue(id > prev);
            prev = id;
        }
    }
}

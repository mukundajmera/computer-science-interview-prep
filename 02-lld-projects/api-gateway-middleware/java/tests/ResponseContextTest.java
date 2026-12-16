import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashMap;
import java.util.Map;

public class ResponseContextTest {

    @Test
    public void testSetAndGetProperties() {
        ResponseContext response = new ResponseContext();
        response.setStatusCode(201);
        response.setBody("{\"status\":\"created\"}");
        response.setHeader("Content-Type", "application/json");

        Assertions.assertEquals(201, response.getStatusCode());
        Assertions.assertEquals("{\"status\":\"created\"}", response.getBody());
        Assertions.assertEquals("application/json", response.getHeader("Content-Type"));
    }

    @Test
    public void testEmptyInitialization() {
        ResponseContext response = new ResponseContext();
        
        Assertions.assertEquals(200, response.getStatusCode());
        Assertions.assertEquals("", response.getBody());
        Assertions.assertNotNull(response.getHeaders());
        Assertions.assertEquals(0, response.getHeaders().size());
    }

    @Test
    public void testSetHeaderThrowsExceptionOnNullName() {
        ResponseContext response = new ResponseContext();
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            response.setHeader(null, "value");
        });
    }
}

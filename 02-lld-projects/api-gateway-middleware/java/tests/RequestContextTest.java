import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashMap;
import java.util.Map;

public class RequestContextTest {

    @Test
    public void testNormalRequestContextCreation() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        RequestContext request = new RequestContext("POST", "/api/test", headers);

        Assertions.assertEquals("POST", request.getMethod());
        Assertions.assertEquals("/api/test", request.getPath());
        Assertions.assertEquals("application/json", request.getHeader("Content-Type"));
    }

    @Test
    public void testEdgeCaseEmptyPathAndMethod() {
        Map<String, String> headers = new HashMap<>();
        // The constructor throws IllegalArgumentException for blank method/path
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new RequestContext(" ", "/path", headers);
        });
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new RequestContext("GET", "", headers);
        });
    }

    @Test
    public void testHeaderMutationAndRetrieval() {
        RequestContext request = new RequestContext("GET", "/test", new HashMap<>());
        request.setHeader("X-Custom", "Value1");
        
        Assertions.assertEquals("Value1", request.getHeader("X-Custom"));
        
        request.setHeader("X-Custom", "Value2");
        Assertions.assertEquals("Value2", request.getHeader("X-Custom"));
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            request.setHeader(null, "Value");
        });
    }
}

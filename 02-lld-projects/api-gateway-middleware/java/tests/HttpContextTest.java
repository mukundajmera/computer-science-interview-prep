import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Map;
import java.util.HashMap;

public class HttpContextTest {

    @Test
    public void testAttributeStorageAndRetrieval() {
        RequestContext request = new RequestContext("GET", "/test", new HashMap<>());
        HttpContext context = new HttpContext(request);

        context.setAttribute("user", "admin");
        context.setAttribute("id", 123);

        Assertions.assertEquals("admin", context.getAttribute("user"));
        Assertions.assertEquals(123, context.getAttribute("id"));
        Assertions.assertEquals(2, context.getAttributes().size());
    }

    @Test
    public void testEmptyAttributesOnNewContext() {
        RequestContext request = new RequestContext("GET", "/test", new HashMap<>());
        HttpContext context = new HttpContext(request);

        Assertions.assertNull(context.getAttribute("nonexistent"));
        Assertions.assertTrue(context.getAttributes().isEmpty());
    }

    @Test
    public void testNullAttributeKeyThrowsException() {
        RequestContext request = new RequestContext("GET", "/test", new HashMap<>());
        HttpContext context = new HttpContext(request);

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            context.setAttribute(null, "value");
        });
    }
}

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Collections;

public class RouteTest {

    @Test
    public void testRouteMatchesCorrectly() {
        BackendHandler handler = context -> {};
        Route route = new Route("/api/users", Collections.emptyList(), Collections.emptyList(), handler);

        Assertions.assertTrue(route.matches("/api/users"));
        Assertions.assertTrue(route.matches("/api/users/123"));
        Assertions.assertFalse(route.matches("/api/users-extra"));
        Assertions.assertFalse(route.matches("/api/user"));
    }

    @Test
    public void testRouteMatchesRootPrefix() {
        BackendHandler handler = context -> {};
        Route route = new Route("/", Collections.emptyList(), Collections.emptyList(), handler);

        Assertions.assertTrue(route.matches("/"));
        Assertions.assertTrue(route.matches("/anything"));
    }

    @Test
    public void testConstructorThrowsExceptionOnInvalidInput() {
        BackendHandler handler = context -> {};
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Route("", Collections.emptyList(), Collections.emptyList(), handler);
        });

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Route("/api", Collections.emptyList(), Collections.emptyList(), null);
        });
    }
}

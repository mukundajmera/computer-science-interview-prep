import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Collections;
import java.util.HashMap;

public class ApiGatewayTest {

    @Test
    public void testSuccessfulRouteHandling() {
        ApiGateway gateway = new ApiGateway();
        gateway.addRoute("/test", context -> {
            context.getResponse().setStatusCode(200);
            context.getResponse().setBody("OK");
        });

        RequestContext request = new RequestContext("GET", "/test", new HashMap<>());
        ResponseContext response = gateway.handle(request);

        Assertions.assertEquals(200, response.getStatusCode());
        Assertions.assertEquals("OK", response.getBody());
    }

    @Test
    public void testUnmatchedRouteReturns404() {
        ApiGateway gateway = new ApiGateway();
        // No routes added
        RequestContext request = new RequestContext("GET", "/unknown", new HashMap<>());
        ResponseContext response = gateway.handle(request);

        Assertions.assertEquals(404, response.getStatusCode());
        Assertions.assertTrue(response.getBody().contains("Not Found"));
    }

    @Test
    public void testHandleNullRequestThrowsException() {
        ApiGateway gateway = new ApiGateway();
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            gateway.handle(null);
        });
    }
}

package v2_extended;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;

public class ApiGatewayTest {

    @Test
    public void testSuccessfulRequestRouting() {
        ApiGateway gateway = new ApiGateway();
        gateway.addRoute("/api", "service-a");
        gateway.registerBackend("service-a", req -> new ApiGateway.Response(200, null, "OK"));

        ApiGateway.Request request = new ApiGateway.Request("/api/test", "GET", null, null);
        ApiGateway.Response response = gateway.handle(request);

        Assertions.assertEquals(200, response.statusCode);
        Assertions.assertEquals("OK", response.body);
    }

    @Test
    public void testUnauthorizedRequestRejection() {
        ApiGateway gateway = new ApiGateway();
        gateway.addFilter(new ApiGateway.AuthFilter());

        ApiGateway.Request request = new ApiGateway.Request("/api", "GET", new HashMap<>(), null);
        ApiGateway.Response response = gateway.handle(request);

        Assertions.assertEquals(401, response.statusCode);
        Assertions.assertEquals("Unauthorized", response.body);
    }

    @Test
    public void testPayloadTooLargeEdgeCase() {
        ApiGateway gateway = new ApiGateway();
        
        StringBuilder largeBody = new StringBuilder();
        for (int i = 0; i < 1024 * 1025; i++) {
            largeBody.append("a");
        }
        
        ApiGateway.Request request = new ApiGateway.Request("/api", "POST", null, largeBody.toString());
        ApiGateway.Response response = gateway.handle(request);

        Assertions.assertEquals(413, response.statusCode);
        Assertions.assertEquals("Payload Too Large", response.body);
    }
}

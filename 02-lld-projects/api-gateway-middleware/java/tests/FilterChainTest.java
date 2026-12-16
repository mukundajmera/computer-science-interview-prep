import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class FilterChainTest {

    @Test
    public void testFilterChainExecutesFiltersAndHandlerInOrder() throws Exception {
        StringBuilder executionOrder = new StringBuilder();
        Filter f1 = (ctx, chain) -> {
            executionOrder.append("1");
            chain.doFilter(ctx);
        };
        Filter f2 = (ctx, chain) -> {
            executionOrder.append("2");
            chain.doFilter(ctx);
        };
        BackendHandler handler = ctx -> executionOrder.append("H");

        FilterChain chain = new FilterChain(Arrays.asList(f1, f2), handler);
        chain.doFilter(new HttpContext(new RequestContext("/test", Collections.emptyMap())));

        Assertions.assertEquals("12H", executionOrder.toString());
    }

    @Test
    public void testFilterChainWithEmptyPipelineExecutesOnlyHandler() throws Exception {
        boolean[] handlerCalled = {false};
        BackendHandler handler = ctx -> handlerCalled[0] = true;

        FilterChain chain = new FilterChain(Collections.emptyList(), handler);
        chain.doFilter(new HttpContext(new RequestContext("/test", Collections.emptyMap())));

        Assertions.assertTrue(handlerCalled[0]);
    }

    @Test
    public void testFilterChainThrowsExceptionWhenContextIsNull() {
        FilterChain chain = new FilterChain(Collections.emptyList(), ctx -> {});
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            chain.doFilter(null);
        });
    }
}

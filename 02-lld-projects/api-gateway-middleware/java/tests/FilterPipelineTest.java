import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class FilterPipelineTest {

    @Test
    public void testMergeOrdersFiltersByOrderAndOrigin() {
        Filter f1 = (ctx, chain) -> {};
        Filter f2 = (ctx, chain) -> {};
        
        // Global filter (order 10)
        List<OrderedFilter> globals = Collections.singletonList(new OrderedFilter("g1", 10, f1));
        // Route filter (order 10)
        List<OrderedFilter> routes = Collections.singletonList(new OrderedFilter("r1", 10, f2));
        
        List<Filter> pipeline = FilterPipeline.merge(globals, routes);
        
        // Rule: At same order, global runs before route.
        Assertions.assertEquals(2, pipeline.size());
        Assertions.assertEquals(f1, pipeline.get(0));
        Assertions.assertEquals(f2, pipeline.get(1));
    }

    @Test
    public void testMergeWithEmptyInputs() {
        List<Filter> pipeline = FilterPipeline.merge(null, null);
        Assertions.assertNotNull(pipeline);
        Assertions.assertEquals(0, pipeline.size());
        
        List<Filter> pipeline2 = FilterPipeline.merge(Collections.emptyList(), Collections.emptyList());
        Assertions.assertEquals(0, pipeline2.size());
    }

    @Test
    public void testMergeHandlesNullInputsGracefully() {
        Filter f1 = (ctx, chain) -> {};
        List<OrderedFilter> globals = Collections.singletonList(new OrderedFilter("g1", 5, f1));
        
        // Should not throw exception when one list is null
        List<Filter> pipeline = FilterPipeline.merge(globals, null);
        Assertions.assertEquals(1, pipeline.size());
        Assertions.assertEquals(f1, pipeline.get(0));
        
        List<Filter> pipeline2 = FilterPipeline.merge(null, globals);
        Assertions.assertEquals(1, pipeline2.size());
        Assertions.assertEquals(f1, pipeline2.get(0));
    }
}

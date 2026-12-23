package v1_append;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class AppendStoreTest {

    @Test
    public void testAppendAndRangeQueryNormalCase() {
        AppendStore store = new AppendStore();
        store.append(100L, 1.0);
        store.append(200L, 2.0);
        store.append(300L, 3.0);

        List<AppendStore.Point> result = store.rangeQuery(150L, 250L);

        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals(200L, result.get(0).ts);
        Assertions.assertEquals(2.0, result.get(0).value);
    }

    @Test
    public void testRangeQueryEmptyResult() {
        AppendStore store = new AppendStore();
        store.append(100L, 1.0);

        List<AppendStore.Point> result = store.rangeQuery(500L, 600L);

        Assertions.assertEquals(0, result.size());
    }

    @Test
    public void testAppendThrowsExceptionOnOutOfOrderWrite() {
        AppendStore store = new AppendStore();
        store.append(200L, 2.0);

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            store.append(100L, 1.0);
        });
    }
}

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class RankedStoreSelectorTest {

    @Test
    public void testRankStoresWithSpecificWorkload() {
        RankedStoreSelector selector = new RankedStoreSelector();
        RankedStoreSelector.Workload workload = new RankedStoreSelector.Workload().with("key_lookups_only");
        
        List<RankedStoreSelector.Ranking> rankings = selector.rankStores(workload);
        
        // KeyValue should have the highest score (3) for key_lookups_only
        Assertions.assertEquals("KeyValue", rankings.get(0).store);
        Assertions.assertEquals(3, rankings.get(0).score);
    }

    @Test
    public void testRankStoresWithEmptyWorkload() {
        RankedStoreSelector selector = new RankedStoreSelector();
        RankedStoreSelector.Workload workload = new RankedStoreSelector.Workload();
        
        List<RankedStoreSelector.Ranking> rankings = selector.rankStores(workload);
        
        // With no needs, scores are 0. Ties keep STORES order, so Relational is first.
        Assertions.assertEquals("Relational", rankings.get(0).store);
        Assertions.assertEquals(0, rankings.get(0).score);
        Assertions.assertEquals(5, rankings.size());
    }

    @Test
    public void testInvalidWorkloadThrowsException() {
        RankedStoreSelector.Workload workload = new RankedStoreSelector.Workload();
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            workload.with("non_existent_need");
        });
        
        RankedStoreSelector selector = new RankedStoreSelector();
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            selector.rankStores(null);
        });
    }
}

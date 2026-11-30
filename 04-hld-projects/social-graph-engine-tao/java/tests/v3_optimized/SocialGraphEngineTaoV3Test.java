package v3_optimized;

import org.junit.Test;
import java.util.List;
import v3_optimized.SocialGraphEngineTaoV3.*;
import static org.junit.Assert.*;

public class SocialGraphEngineTaoV3Test {

    private static Association edge(long id1, long id2, long ts) {
        return new Association(id1, 1, id2, ts, "d" + id2);
    }

    @Test
    public void indexRangeBoundariesInclusive() {
        TimeOrderedIndex index = new TimeOrderedIndex();
        for (long ts = 5; ts <= 10; ts++) index.add(edge(1, ts, ts));
        List<Association> out = index.range(6, 9);
        assertEquals(4, out.size());
        assertEquals(9, out.get(0).timestamp); // newest first
        assertEquals(6, out.get(3).timestamp);
    }

    @Test
    public void indexLargeListCorrectness() {
        TimeOrderedIndex index = new TimeOrderedIndex();
        for (long i = 0; i < 1000; i++) index.add(edge(1, i, i)); // ascending insert
        List<Association> out = index.range(100, 199);
        assertEquals(100, out.size());
        for (int i = 0; i < out.size(); i++) assertEquals(199 - i, out.get(i).timestamp);
    }

    @Test
    public void timestampTiesOrderById2Desc() {
        TimeOrderedIndex index = new TimeOrderedIndex();
        index.add(edge(1, 7, 50));
        index.add(edge(1, 9, 50));
        index.add(edge(1, 8, 50));
        List<Association> out = index.range(50, 50);
        assertEquals(3, out.size());
        assertEquals(9, out.get(0).id2);
        assertEquals(7, out.get(2).id2);
    }

    @Test
    public void followerServesThenInvalidatesOnWrite() {
        GraphEngine engine = new GraphEngine();
        engine.follower.addAssociation(edge(1, 1, 100));
        assertEquals(1, engine.follower.getAssociations(1, 1).size());
        assertEquals(1, engine.follower.cachedLists());
        engine.follower.addAssociation(edge(1, 2, 200)); // live bus invalidates follower
        List<Association> out = engine.follower.getAssociations(1, 1);
        assertEquals(2, out.size());
        assertEquals(200, out.get(0).timestamp);
    }

    @Test
    public void busLagServesStaleThenReconnectFlushes() {
        GraphEngine engine = new GraphEngine();
        engine.follower.addAssociation(edge(1, 1, 100));
        engine.follower.getAssociations(1, 1); // fill follower cache
        engine.follower.setBusLive(false);
        engine.leader.addAssociation(edge(1, 2, 200)); // event queued, not delivered
        assertEquals(1, engine.follower.getAssociations(1, 1).size()); // stale copy
        int delivered = engine.reconnectBus();
        assertEquals(1, delivered);
        assertEquals(2, engine.follower.getAssociations(1, 1).size());
    }

    @Test
    public void supernodeRangeSpansBuckets() {
        GraphEngine engine = new GraphEngine();
        for (long id2 = 0; id2 < 50; id2++) engine.leader.addAssociation(edge(1000, id2, 1000 + id2));
        List<Association> out = engine.leader.assocRange(1000, 1, 1010, 1029);
        assertEquals(20, out.size());
        assertEquals(1029, out.get(0).timestamp);
        assertEquals(50, engine.leader.assocCount(1000, 1));
    }

    @Test
    public void deleteRemovesFromIndexAndFollowerAfterInvalidation() {
        GraphEngine engine = new GraphEngine();
        engine.follower.addAssociation(edge(1, 1, 100));
        engine.follower.addAssociation(edge(1, 2, 200));
        engine.follower.getAssociations(1, 1);
        engine.follower.deleteAssociation(1, 1, 2);
        assertEquals(1, engine.follower.getAssociations(1, 1).size());
        assertEquals(1, engine.follower.assocRange(1, 1, 0, 1000).size());
        assertEquals(0, engine.follower.assocRange(1, 1, 150, 250).size());
    }
}

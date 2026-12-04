import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class LiveCommentsStreamServiceV2Test {

    // Reference fake used to exercise the contract end to end (the v2 file only
    // declares interfaces, so behavior pins apply to this fake, while the
    // interface surface is pinned reflectively).
    static class FakeProjectionStore implements LiveCommentsStreamServiceProjectionStore {
        final List<String> snapshots = new ArrayList<>();
        public void upsertProjection(String id, String snapshot) { snapshots.add(snapshot); }
        public List<String> recent(int limit) {
            return snapshots.subList(Math.max(0, snapshots.size() - limit), snapshots.size());
        }
    }

    static class FakeServiceV2 implements LiveCommentsStreamServiceV2 {
        final Map<String, String> objects = new HashMap<>();
        final FakeProjectionStore store = new FakeProjectionStore();
        final Set<String> seenKeys = new HashSet<>();
        int nextId = 1;
        public String create(String ownerId, String payload) {
            String id = "obj" + nextId++;
            objects.put(id, payload);
            store.upsertProjection(id, payload);
            return id;
        }
        public void publishMutation(String id, String mutationPayload, String idempotencyKey) {
            if (seenKeys.contains(idempotencyKey)) return;
            seenKeys.add(idempotencyKey);
            String updated = objects.get(id) + mutationPayload;
            objects.put(id, updated);
            store.upsertProjection(id, updated);
        }
        public List<String> readRecent(int limit) { return store.recent(limit); }
    }

    // 1. The v2 service contract declares exactly create/publishMutation/readRecent
    //    with the pinned signatures.
    @Test
    public void serviceContractDeclaresScaledSurface() throws Exception {
        Method create = LiveCommentsStreamServiceV2.class.getMethod("create", String.class, String.class);
        assertEquals(String.class, create.getReturnType());

        Method publish = LiveCommentsStreamServiceV2.class.getMethod(
            "publishMutation", String.class, String.class, String.class);
        assertEquals(void.class, publish.getReturnType());

        Method read = LiveCommentsStreamServiceV2.class.getMethod("readRecent", int.class);
        assertEquals(List.class, read.getReturnType());
    }

    // 2. The projection store contract declares upsertProjection/recent.
    @Test
    public void projectionStoreContractDeclared() throws Exception {
        Method upsert = LiveCommentsStreamServiceProjectionStore.class.getMethod(
            "upsertProjection", String.class, String.class);
        assertEquals(void.class, upsert.getReturnType());

        Method recent = LiveCommentsStreamServiceProjectionStore.class.getMethod("recent", int.class);
        assertEquals(List.class, recent.getReturnType());
    }

    // 3. A reference implementation driven through the contract: create projects a
    //    snapshot, a mutation with a fresh idempotency key updates the projection,
    //    and a duplicate key is dropped.
    @Test
    public void referenceImplementationRoundTrip() {
        FakeServiceV2 service = new FakeServiceV2();

        String id = service.create("user1", "Hello");
        service.publishMutation(id, " (updated)", "key-1");
        service.publishMutation(id, " (updated)", "key-1");

        List<String> recent = service.readRecent(10);
        assertEquals(2, recent.size());
        assertEquals("Hello (updated)", recent.get(1));
    }

    // 4. Edge: readRecent with a limit larger than the projection count returns all
    //    projections in insertion order.
    @Test
    public void readRecentLimitBeyondSizeReturnsAll() {
        FakeServiceV2 service = new FakeServiceV2();
        service.create("user1", "a");
        service.create("user1", "b");

        List<String> recent = service.readRecent(10);
        assertEquals(2, recent.size());
        assertEquals("a", recent.get(0));
        assertEquals("b", recent.get(1));
    }
}

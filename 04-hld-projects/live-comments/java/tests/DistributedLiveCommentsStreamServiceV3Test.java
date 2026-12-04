import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DistributedLiveCommentsStreamServiceV3Test {

    // Reference fake used to exercise the contract end to end (the v3 file only
    // declares interfaces, so behavior pins apply to this fake, while the
    // interface surface is pinned reflectively).
    static class FakeIdempotencyStore implements DistributedIdempotencyStore {
        final Set<String> claimed = new HashSet<>();
        public boolean claim(String key, long ttlMs) { return claimed.add(key); }
    }

    static class FakeServiceV3 implements DistributedLiveCommentsStreamService {
        final Map<String, Map<String, String>> regionViews = new HashMap<>();
        final FakeIdempotencyStore idempotency = new FakeIdempotencyStore();
        int nextId = 1;
        public String create(String ownerId, String payload, String region) {
            String id = "obj" + nextId++;
            regionViews.computeIfAbsent(region, r -> new HashMap<>()).put(id, payload);
            return id;
        }
        public void mutateWithReplayToken(String id, String mutationPayload,
                                          String idempotencyKey, String replayToken) {
            if (!idempotency.claim(idempotencyKey, 60000)) return;
            for (Map<String, String> view : regionViews.values()) {
                if (view.containsKey(id)) {
                    view.put(id, view.get(id) + mutationPayload);
                }
            }
        }
        public List<String> readRegionView(String region, int limit) {
            List<String> all = new ArrayList<>(regionViews.getOrDefault(region, new HashMap<>()).values());
            return all.subList(0, Math.min(limit, all.size()));
        }
    }

    // 1. The v3 service contract declares create/mutateWithReplayToken/readRegionView
    //    with the pinned signatures.
    @Test
    public void serviceContractDeclaresDistributedSurface() throws Exception {
        Method create = DistributedLiveCommentsStreamService.class.getMethod(
            "create", String.class, String.class, String.class);
        assertEquals(String.class, create.getReturnType());

        Method mutate = DistributedLiveCommentsStreamService.class.getMethod(
            "mutateWithReplayToken", String.class, String.class, String.class, String.class);
        assertEquals(void.class, mutate.getReturnType());

        Method read = DistributedLiveCommentsStreamService.class.getMethod(
            "readRegionView", String.class, int.class);
        assertEquals(List.class, read.getReturnType());
    }

    // 2. The distributed idempotency store contract declares claim(key, ttlMs)
    //    returning boolean.
    @Test
    public void idempotencyStoreContractDeclared() throws Exception {
        Method claim = DistributedIdempotencyStore.class.getMethod("claim", String.class, long.class);
        assertEquals(boolean.class, claim.getReturnType());
    }

    // 3. A reference implementation driven through the contract: creates land in
    //    their region's view, a mutation with a fresh key updates the view, and a
    //    replayed key is dropped by the idempotency claim.
    @Test
    public void referenceImplementationRoundTrip() {
        FakeServiceV3 service = new FakeServiceV3();

        String id = service.create("user1", "Hello", "US-EAST");
        service.create("user2", "Bonjour", "EU-WEST");

        service.mutateWithReplayToken(id, " - updated", "key-1", "token-1");
        service.mutateWithReplayToken(id, " - updated", "key-1", "token-2");

        List<String> usView = service.readRegionView("US-EAST", 10);
        assertEquals(1, usView.size());
        assertEquals("Hello - updated", usView.get(0));
        assertEquals(1, service.readRegionView("EU-WEST", 10).size());
    }

    // 4. Edge: reading a region with no objects returns an empty view.
    @Test
    public void readRegionViewOfEmptyRegionIsEmpty() {
        FakeServiceV3 service = new FakeServiceV3();
        assertTrue(service.readRegionView("AP-SOUTH", 10).isEmpty());
    }
}

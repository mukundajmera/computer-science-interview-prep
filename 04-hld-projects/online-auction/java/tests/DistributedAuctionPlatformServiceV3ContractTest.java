import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Contract pins for the v3-distributed track. The v3 folder holds only two
 * interfaces (no implementation), so these tests pin the declared surface by
 * reflection. The existing multi-version AuctionPlatformServiceTest.java is
 * left as is. Compile against the v3-distributed folder.
 */
class DistributedAuctionPlatformServiceV3ContractTest {

    private static Method method(Class<?> type, String name) {
        for (Method m : type.getDeclaredMethods()) {
            if (m.getName().equals(name)) {
                return m;
            }
        }
        fail("missing method " + name + " on " + type.getName());
        return null;
    }

    private static TreeSet<String> methodNames(Class<?> type) {
        TreeSet<String> names = new TreeSet<>();
        for (Method m : type.getDeclaredMethods()) {
            names.add(m.getName());
        }
        return names;
    }

    @Test
    void testServiceInterfaceIsPublicWithExactlyThreeOperations() {
        Class<?> type = DistributedAuctionPlatformService.class;

        assertTrue(type.isInterface());
        assertTrue(Modifier.isPublic(type.getModifiers()));
        assertEquals(new TreeSet<>(Arrays.asList("create", "mutateWithReplayToken", "readRegionView")),
            methodNames(type));
    }

    @Test
    void testServiceOperationSignaturesCarryRegionAndReplayToken() {
        Class<?> type = DistributedAuctionPlatformService.class;

        Method create = method(type, "create");
        assertEquals(Arrays.<Class<?>>asList(String.class, String.class, String.class), Arrays.asList(create.getParameterTypes()));
        assertEquals(String.class, create.getReturnType());

        Method mutate = method(type, "mutateWithReplayToken");
        assertEquals(Arrays.<Class<?>>asList(String.class, String.class, String.class, String.class), Arrays.asList(mutate.getParameterTypes()));
        assertEquals(void.class, mutate.getReturnType());

        Method view = method(type, "readRegionView");
        assertEquals(Arrays.<Class<?>>asList(String.class, int.class), Arrays.asList(view.getParameterTypes()));
        assertEquals("java.util.List<java.lang.String>", view.getGenericReturnType().getTypeName());
    }

    @Test
    void testIdempotencyStoreIsPackagePrivateClaimWithTtl() {
        Class<?> type = DistributedIdempotencyStore.class;

        assertTrue(type.isInterface());
        assertFalse(Modifier.isPublic(type.getModifiers()));
        assertEquals(new TreeSet<>(Arrays.asList("claim")), methodNames(type));

        Method claim = method(type, "claim");
        assertEquals(Arrays.<Class<?>>asList(String.class, long.class), Arrays.asList(claim.getParameterTypes()));
        assertEquals(boolean.class, claim.getReturnType());
    }

    /**
     * Exercises fakes defined in this test, not production code: the claim
     * result lets an implementation apply a mutation once per idempotency key.
     */
    static class FakeIdempotencyStore implements DistributedIdempotencyStore {
        private final Set<String> claimed = new HashSet<>();

        @Override
        public boolean claim(String key, long ttlMs) {
            return claimed.add(key);
        }
    }

    @Test
    void testFakeIdempotencyStoreClaimsEachKeyOnce() {
        DistributedIdempotencyStore store = new FakeIdempotencyStore();

        assertTrue(store.claim("k1", 1000L));
        assertFalse(store.claim("k1", 1000L));
        assertTrue(store.claim("k2", 1000L));
    }

    @Test
    void testFakeServiceKeepsRegionViewsSeparate() {
        // Exercises an anonymous fake defined in this test, not production code.
        final java.util.Map<String, List<String>> regions = new java.util.HashMap<>();
        DistributedAuctionPlatformService service = new DistributedAuctionPlatformService() {
            @Override
            public String create(String ownerId, String payload, String region) {
                regions.computeIfAbsent(region, r -> new java.util.ArrayList<>()).add(payload);
                return String.valueOf(regions.get(region).size());
            }

            @Override
            public void mutateWithReplayToken(String id, String mutationPayload,
                                              String idempotencyKey, String replayToken) {
            }

            @Override
            public List<String> readRegionView(String region, int limit) {
                List<String> view = regions.getOrDefault(region, new java.util.ArrayList<>());
                return view.subList(0, Math.min(limit, view.size()));
            }
        };

        service.create("seller", "lot-eu", "eu");
        service.create("seller", "lot-us", "us");

        assertEquals(Arrays.asList("lot-eu"), service.readRegionView("eu", 10));
        assertEquals(Arrays.asList("lot-us"), service.readRegionView("us", 10));
        assertTrue(service.readRegionView("ap", 10).isEmpty());
    }
}

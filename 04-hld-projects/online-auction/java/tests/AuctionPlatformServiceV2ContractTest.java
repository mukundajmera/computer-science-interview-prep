import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;

/**
 * Contract pins for the v2-scaled track. The v2 folder holds only two
 * interfaces (no implementation), so these tests pin the declared surface by
 * reflection. The existing multi-version AuctionPlatformServiceTest.java is
 * left as is. Compile against the v2-scaled folder.
 */
class AuctionPlatformServiceV2ContractTest {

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
        Class<?> type = AuctionPlatformServiceV2.class;

        assertTrue(type.isInterface());
        assertTrue(Modifier.isPublic(type.getModifiers()));
        assertEquals(new TreeSet<>(Arrays.asList("create", "publishMutation", "readRecent")),
            methodNames(type));
    }

    @Test
    void testServiceOperationSignatures() {
        Class<?> type = AuctionPlatformServiceV2.class;

        Method create = method(type, "create");
        assertEquals(Arrays.<Class<?>>asList(String.class, String.class), Arrays.asList(create.getParameterTypes()));
        assertEquals(String.class, create.getReturnType());

        Method publish = method(type, "publishMutation");
        assertEquals(Arrays.<Class<?>>asList(String.class, String.class, String.class), Arrays.asList(publish.getParameterTypes()));
        assertEquals(void.class, publish.getReturnType());

        Method read = method(type, "readRecent");
        assertEquals(Arrays.<Class<?>>asList(int.class), Arrays.asList(read.getParameterTypes()));
        assertEquals("java.util.List<java.lang.String>", read.getGenericReturnType().getTypeName());
    }

    @Test
    void testProjectionStoreInterfaceIsPackagePrivateWithUpsertAndRecent() {
        Class<?> type = AuctionPlatformServiceProjectionStore.class;

        assertTrue(type.isInterface());
        assertFalse(Modifier.isPublic(type.getModifiers()));
        assertEquals(new TreeSet<>(Arrays.asList("recent", "upsertProjection")), methodNames(type));

        Method upsert = method(type, "upsertProjection");
        assertEquals(Arrays.<Class<?>>asList(String.class, String.class), Arrays.asList(upsert.getParameterTypes()));
        assertEquals(void.class, upsert.getReturnType());

        Method recent = method(type, "recent");
        assertEquals(Arrays.<Class<?>>asList(int.class), Arrays.asList(recent.getParameterTypes()));
        assertEquals("java.util.List<java.lang.String>", recent.getGenericReturnType().getTypeName());
    }

    /**
     * Exercises a fake defined in this test, not production code: it checks
     * that the two interfaces can be implemented together as the v2 contract
     * describes (publish updates the projection that readRecent returns,
     * newest first).
     */
    static class FakeProjectionStore implements AuctionPlatformServiceProjectionStore {
        private final List<String> snapshots = new ArrayList<>();

        @Override
        public void upsertProjection(String id, String snapshot) {
            snapshots.add(0, id + ":" + snapshot);
        }

        @Override
        public List<String> recent(int limit) {
            return new ArrayList<>(snapshots.subList(0, Math.min(limit, snapshots.size())));
        }
    }

    static class FakeService implements AuctionPlatformServiceV2 {
        private final AuctionPlatformServiceProjectionStore store;
        private int next = 1;

        FakeService(AuctionPlatformServiceProjectionStore store) {
            this.store = store;
        }

        @Override
        public String create(String ownerId, String payload) {
            String id = String.valueOf(next++);
            store.upsertProjection(id, payload);
            return id;
        }

        @Override
        public void publishMutation(String id, String mutationPayload, String idempotencyKey) {
            store.upsertProjection(id, mutationPayload);
        }

        @Override
        public List<String> readRecent(int limit) {
            return store.recent(limit);
        }
    }

    @Test
    void testFakeImplementationOfV2ContractRoundTrips() {
        AuctionPlatformServiceV2 service = new FakeService(new FakeProjectionStore());

        String id = service.create("seller", "lot-1");
        service.publishMutation(id, "lot-1-updated", "key-1");

        assertEquals(Arrays.asList("1:lot-1-updated", "1:lot-1"), service.readRecent(10));
        assertEquals(Arrays.asList("1:lot-1-updated"), service.readRecent(1));
        assertTrue(service.readRecent(0).isEmpty());
    }
}

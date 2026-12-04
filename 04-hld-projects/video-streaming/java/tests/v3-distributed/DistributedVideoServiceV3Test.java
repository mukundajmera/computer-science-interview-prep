package video.v3;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Contract pins for the v3-distributed track. The v3 folder holds only one
 * public interface (DistributedVideoService.java, no implementation), so these
 * tests pin the declared surface by reflection and round-trip a fake defined
 * in this file. The existing v1 VideoServiceTest.java is left as is. Compile
 * against the v3-distributed folder.
 */
class DistributedVideoServiceV3Test {

    private static Method method(String name) {
        for (Method m : DistributedVideoService.class.getDeclaredMethods()) {
            if (m.getName().equals(name)) {
                return m;
            }
        }
        fail("missing method " + name);
        return null;
    }

    @Test
    void testInterfaceIsPlainPublicWithExactlyThreeOperations() {
        Class<?> type = DistributedVideoService.class;
        TreeSet<String> names = new TreeSet<>();
        for (Method m : type.getDeclaredMethods()) {
            names.add(m.getName());
            assertFalse(m.isDefault());
            assertFalse(Modifier.isStatic(m.getModifiers()));
            assertEquals(0, m.getExceptionTypes().length, m.getName());
        }

        assertTrue(type.isInterface());
        assertTrue(Modifier.isPublic(type.getModifiers()));
        assertEquals(0, type.getTypeParameters().length);
        assertEquals(0, type.getDeclaredFields().length);
        assertEquals(new TreeSet<>(Arrays.asList("rebuildManifestIndex", "replicateHotAsset", "resolveIngestRegion")),
            names);
    }

    @Test
    void testOperationSignatures() {
        Method resolve = method("resolveIngestRegion");
        assertEquals(Arrays.<Class<?>>asList(String.class), Arrays.<Class<?>>asList(resolve.getParameterTypes()));
        assertEquals(String.class, resolve.getReturnType());

        Method replicate = method("replicateHotAsset");
        assertEquals(Arrays.<Class<?>>asList(String.class, String.class),
            Arrays.<Class<?>>asList(replicate.getParameterTypes()));
        assertEquals(void.class, replicate.getReturnType());

        Method rebuild = method("rebuildManifestIndex");
        assertEquals(Arrays.<Class<?>>asList(String.class), Arrays.<Class<?>>asList(rebuild.getParameterTypes()));
        assertEquals(void.class, rebuild.getReturnType());
    }

    /**
     * A fake defined in this test, not production code: ingest goes to the
     * client's region when it is known and otherwise to a default, and
     * replication and index rebuilds are recorded per region.
     */
    static class FakeService implements DistributedVideoService {
        final List<String> knownRegions = Arrays.asList("us-east", "eu-west");
        final Map<String, List<String>> replicated = new HashMap<>();
        final List<String> rebuilt = new ArrayList<>();

        @Override
        public String resolveIngestRegion(String clientRegion) {
            return knownRegions.contains(clientRegion) ? clientRegion : "us-east";
        }

        @Override
        public void replicateHotAsset(String videoId, String targetRegion) {
            replicated.computeIfAbsent(targetRegion, k -> new ArrayList<>()).add(videoId);
        }

        @Override
        public void rebuildManifestIndex(String region) {
            rebuilt.add(region);
        }
    }

    @Test
    void testFakeImplementationRoutesReplicatesAndRebuilds() {
        FakeService service = new FakeService();
        DistributedVideoService api = service;

        assertEquals("eu-west", api.resolveIngestRegion("eu-west"));
        assertEquals("us-east", api.resolveIngestRegion("mars"));

        api.replicateHotAsset("vid-1", "eu-west");
        api.replicateHotAsset("vid-2", "eu-west");
        api.rebuildManifestIndex("eu-west");

        assertEquals(Arrays.asList("vid-1", "vid-2"), service.replicated.get("eu-west"));
        assertNull(service.replicated.get("us-east"));
        assertEquals(Arrays.asList("eu-west"), service.rebuilt);
    }
}

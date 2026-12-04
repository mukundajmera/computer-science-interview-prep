package video.v2;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Contract pins for the v2-scaled track. The v2 folder holds only three
 * package-private interfaces (CachedVideoService.java, no implementation), so
 * these tests pin the declared surface by reflection and round-trip fakes
 * defined in this file. The existing v1 VideoServiceTest.java is left as is.
 * Compile against the v2-scaled folder.
 */
class CachedVideoServiceV2Test {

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

    private static List<Class<?>> params(Method m) {
        return Arrays.<Class<?>>asList(m.getParameterTypes());
    }

    private static void assertPlainInterface(Class<?> type) {
        assertTrue(type.isInterface(), type.getSimpleName());
        assertFalse(Modifier.isPublic(type.getModifiers()));
        assertEquals(0, type.getTypeParameters().length, type.getSimpleName());
        assertEquals(0, type.getDeclaredFields().length, type.getSimpleName());
        for (Method m : type.getDeclaredMethods()) {
            assertFalse(m.isDefault());
            assertFalse(Modifier.isStatic(m.getModifiers()));
            assertEquals(0, m.getExceptionTypes().length, m.getName());
        }
    }

    @Test
    void testProcessingOrchestratorSurface() {
        Class<?> type = ProcessingOrchestrator.class;

        assertPlainInterface(type);
        assertEquals(new TreeSet<>(Arrays.asList("enqueueVariantJobs", "markFailed", "markVariantReady")),
            methodNames(type));
        assertEquals(Arrays.<Class<?>>asList(String.class), params(method(type, "enqueueVariantJobs")));
        assertEquals(Arrays.<Class<?>>asList(String.class, String.class), params(method(type, "markVariantReady")));
        assertEquals(Arrays.<Class<?>>asList(String.class, String.class), params(method(type, "markFailed")));
        for (Method m : type.getDeclaredMethods()) {
            assertEquals(void.class, m.getReturnType(), m.getName());
        }
    }

    @Test
    void testUploadPartRegistrySurface() {
        Class<?> type = UploadPartRegistry.class;

        assertPlainInterface(type);
        assertEquals(new TreeSet<>(Arrays.asList("hasAllParts", "recordPart")), methodNames(type));

        Method record = method(type, "recordPart");
        assertEquals(Arrays.<Class<?>>asList(String.class, int.class, String.class), params(record));
        assertEquals(void.class, record.getReturnType());

        Method has = method(type, "hasAllParts");
        assertEquals(Arrays.<Class<?>>asList(String.class, int.class), params(has));
        assertEquals(boolean.class, has.getReturnType());
    }

    @Test
    void testManifestReadinessStoreSurface() {
        Class<?> type = ManifestReadinessStore.class;

        assertPlainInterface(type);
        assertEquals(new TreeSet<>(Arrays.asList("getState", "setState")), methodNames(type));

        Method get = method(type, "getState");
        assertEquals(Arrays.<Class<?>>asList(String.class), params(get));
        assertEquals(String.class, get.getReturnType());

        Method set = method(type, "setState");
        assertEquals(Arrays.<Class<?>>asList(String.class, String.class), params(set));
        assertEquals(void.class, set.getReturnType());
    }

    /**
     * Fakes defined in this test, not production code. They only show that the
     * three interfaces can be implemented together the way the names suggest
     * (all parts recorded, jobs queued, then ready or failed).
     */
    static class FakeRegistry implements UploadPartRegistry {
        final Map<String, Map<Integer, String>> parts = new HashMap<>();

        @Override
        public void recordPart(String sessionId, int partNumber, String etag) {
            parts.computeIfAbsent(sessionId, k -> new HashMap<>()).put(partNumber, etag);
        }

        @Override
        public boolean hasAllParts(String sessionId, int expectedParts) {
            Map<Integer, String> seen = parts.get(sessionId);
            if (seen == null) {
                return false;
            }
            for (int i = 1; i <= expectedParts; i++) {
                if (!seen.containsKey(i)) {
                    return false;
                }
            }
            return true;
        }
    }

    static class FakeStore implements ManifestReadinessStore {
        final Map<String, String> states = new HashMap<>();

        @Override
        public String getState(String videoId) {
            return states.getOrDefault(videoId, "UNKNOWN");
        }

        @Override
        public void setState(String videoId, String state) {
            states.put(videoId, state);
        }
    }

    static class FakeOrchestrator implements ProcessingOrchestrator {
        final ManifestReadinessStore store;
        final List<String> queued = new ArrayList<>();
        final Set<String> ready = new HashSet<>();

        FakeOrchestrator(ManifestReadinessStore store) {
            this.store = store;
        }

        @Override
        public void enqueueVariantJobs(String videoId) {
            queued.add(videoId);
            store.setState(videoId, "PROCESSING");
        }

        @Override
        public void markVariantReady(String videoId, String variant) {
            ready.add(videoId + "/" + variant);
            store.setState(videoId, "READY");
        }

        @Override
        public void markFailed(String videoId, String reason) {
            store.setState(videoId, "FAILED");
        }
    }

    @Test
    void testFakeRegistryReportsAllPartsOnlyWhenEveryPartIsRecorded() {
        UploadPartRegistry registry = new FakeRegistry();

        assertFalse(registry.hasAllParts("s1", 2));
        registry.recordPart("s1", 1, "etag-1");
        assertFalse(registry.hasAllParts("s1", 2));
        registry.recordPart("s1", 2, "etag-2");
        assertTrue(registry.hasAllParts("s1", 2));
        // another session is unaffected, and re-recording a part keeps the count
        assertFalse(registry.hasAllParts("s2", 1));
        registry.recordPart("s1", 2, "etag-2b");
        assertTrue(registry.hasAllParts("s1", 2));
    }

    @Test
    void testFakeOrchestratorDrivesReadinessStore() {
        ManifestReadinessStore store = new FakeStore();
        FakeOrchestrator orchestrator = new FakeOrchestrator(store);

        assertEquals("UNKNOWN", store.getState("v1"));
        orchestrator.enqueueVariantJobs("v1");
        assertEquals("PROCESSING", store.getState("v1"));
        orchestrator.markVariantReady("v1", "720p");
        assertEquals("READY", store.getState("v1"));
        assertTrue(orchestrator.ready.contains("v1/720p"));

        orchestrator.enqueueVariantJobs("v2");
        orchestrator.markFailed("v2", "transcode error");
        assertEquals("FAILED", store.getState("v2"));
        assertEquals("READY", store.getState("v1"));
        assertEquals(Arrays.asList("v1", "v2"), orchestrator.queued);
    }
}

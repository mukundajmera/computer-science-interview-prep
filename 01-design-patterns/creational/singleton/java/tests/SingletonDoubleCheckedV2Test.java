import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

class SingletonDoubleCheckedV2Test {

    @Test
    @DisplayName("getInstance returns the same object on every call")
    void testSameInstance() {
        assertSame(Singleton.getInstance(), Singleton.getInstance());
    }

    @Test
    @DisplayName("Threads all receive one instance")
    void testThreadsGetOneInstance() throws Exception {
        List<Singleton> seen = new ArrayList<>();
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            Thread t = new Thread(() -> {
                Singleton s = Singleton.getInstance();
                synchronized (seen) {
                    seen.add(s);
                }
            });
            threads.add(t);
            t.start();
        }
        for (Thread t : threads) {
            t.join();
        }
        assertEquals(8, seen.size());
        for (Singleton s : seen) {
            assertSame(seen.get(0), s);
        }
    }

    @Test
    @DisplayName("Reflection cannot build a second instance once one exists")
    void testReflectionConstructorRejected() throws Exception {
        Singleton.getInstance();
        Constructor<Singleton> constructor = Singleton.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        InvocationTargetException thrown = assertThrows(InvocationTargetException.class,
            () -> constructor.newInstance());
        assertTrue(thrown.getCause() instanceof RuntimeException);
        assertTrue(thrown.getCause().getMessage().contains("getInstance"));
    }

    @Test
    @DisplayName("clone is blocked")
    void testCloneBlocked() throws Exception {
        Method clone = Singleton.class.getDeclaredMethod("clone");
        clone.setAccessible(true);
        InvocationTargetException thrown = assertThrows(InvocationTargetException.class,
            () -> clone.invoke(Singleton.getInstance()));
        assertTrue(thrown.getCause() instanceof CloneNotSupportedException);
    }

    @Test
    @DisplayName("readResolve hands back the single instance")
    void testReadResolve() throws Exception {
        Method readResolve = Singleton.class.getDeclaredMethod("readResolve");
        readResolve.setAccessible(true);
        assertSame(Singleton.getInstance(), readResolve.invoke(Singleton.getInstance()));
    }

    @Test
    @DisplayName("The instance field is volatile")
    void testInstanceFieldVolatile() throws Exception {
        int modifiers = Singleton.class.getDeclaredField("instance").getModifiers();
        assertTrue(java.lang.reflect.Modifier.isVolatile(modifiers));
    }
}

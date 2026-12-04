import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import v3optimized.DistributedLock;

/** Tests for the v3 distributed lock: a fair FIFO wait queue. The tests before the queue tests repeat the v2 rules and pins the v3 code inherits. The folder is compiled alone, so no other version is involved. */
public class DistributedLockV3Test {
    private static class FakeClock implements java.util.function.LongSupplier {
        long now = 100_000;

        @Override
        public long getAsLong() {
            return now;
        }
    }

    private static Long tok(long n) {
        return Long.valueOf(n);
    }

    private static String messageOf(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return expected.getMessage();
        }
        return "no exception";
    }

    @Test
    @DisplayName("first write is accepted and read back")
    void firstWrite() {
        DistributedLock.FencedStore store = new DistributedLock.FencedStore();
        assertTrue(store.write("k", 5, "a"));
        assertEquals("a", store.read("k"));
        assertEquals(5L, store.highestToken("k"));
    }

    @Test
    @DisplayName("unknown key reads null and token zero")
    void unknownKey() {
        DistributedLock.FencedStore store = new DistributedLock.FencedStore();
        assertNull(store.read("nope"));
        assertEquals(0L, store.highestToken("nope"));
    }

    @Test
    @DisplayName("older token is rejected and the value is kept")
    void olderRejected() {
        DistributedLock.FencedStore store = new DistributedLock.FencedStore();
        store.write("k", 5, "new");
        assertFalse(store.write("k", 4, "stale"));
        assertEquals("new", store.read("k"));
        assertEquals(5L, store.highestToken("k"));
    }

    @Test
    @DisplayName("equal token is accepted")
    void equalAccepted() {
        DistributedLock.FencedStore store = new DistributedLock.FencedStore();
        store.write("k", 5, "one");
        assertTrue(store.write("k", 5, "two"));
        assertEquals("two", store.read("k"));
    }

    @Test
    @DisplayName("newer token is accepted and raises the floor")
    void newerAccepted() {
        DistributedLock.FencedStore store = new DistributedLock.FencedStore();
        store.write("k", 5, "one");
        assertTrue(store.write("k", 9, "two"));
        assertEquals(9L, store.highestToken("k"));
        assertFalse(store.write("k", 8, "three"));
    }

    @Test
    @DisplayName("keys are fenced independently")
    void independentKeys() {
        DistributedLock.FencedStore store = new DistributedLock.FencedStore();
        store.write("a", 9, "x");
        assertTrue(store.write("b", 1, "y"));
        assertEquals("y", store.read("b"));
        assertEquals(1L, store.highestToken("b"));
    }

    @Test
    @DisplayName("a rejected write does not lower the floor")
    void rejectedKeepsFloor() {
        DistributedLock.FencedStore store = new DistributedLock.FencedStore();
        store.write("k", 5, "x");
        store.write("k", 2, "y");
        assertEquals(5L, store.highestToken("k"));
    }

    @Test
    @DisplayName("token must be positive and key must not be null")
    void validation() {
        DistributedLock.FencedStore store = new DistributedLock.FencedStore();
        assertEquals("token must be a positive int", messageOf(() -> store.write("k", 0, "v")));
        assertEquals("token must be a positive int", messageOf(() -> store.write("k", -1, "v")));
        assertEquals("key must be a string", messageOf(() -> store.write(null, 1, "v")));
        assertNull(store.read("k"));
        assertEquals(0L, store.highestToken("k"));
        assertTrue(store.write("k", 1, "ok"));
    }

    @Test
    @DisplayName("an expired holder is fenced out by the new holder")
    void expiredHolderFenced() {
        FakeClock clock = new FakeClock();
        DistributedLock.LockServer server = new DistributedLock.LockServer(clock);
        DistributedLock.FencedStore store = new DistributedLock.FencedStore();
        Long old = server.acquire("r", "a", 5000);
        assertEquals(tok(1), old);
        clock.now += 6000;
        Long fresh = server.acquire("r", "b", 5000);
        assertEquals(tok(2), fresh);
        assertTrue(store.write("r", fresh, "from b"));
        assertFalse(store.write("r", old, "from a"));
        assertEquals("from b", store.read("r"));
    }

    @Test
    @DisplayName("a lease expires exactly at its ttl")
    void expiresAtTtl() {
        FakeClock clock = new FakeClock();
        DistributedLock.LockServer server = new DistributedLock.LockServer(clock);
        server.acquire("r", "a", 5000);
        clock.now += 4999;
        assertNull(server.acquire("r", "b", 5000));
        clock.now += 1;
        assertEquals(tok(2), server.acquire("r", "b", 5000));
    }

    @Test
    @DisplayName("same client reacquire gets a fresh larger token; tokens grow across locks")
    void tokensGrow() {
        DistributedLock.LockServer server = new DistributedLock.LockServer(new FakeClock());
        assertEquals(tok(1), server.acquire("r", "a", 5000));
        assertEquals(tok(2), server.acquire("r", "a", 5000));
        assertEquals(tok(3), server.acquire("r2", "a", 5000));
    }

    @Test
    @DisplayName("renew checks owner, token and expiry")
    void renewChecks() {
        FakeClock clock = new FakeClock();
        DistributedLock.LockServer server = new DistributedLock.LockServer(clock);
        long token = server.acquire("r", "a", 5000);
        assertFalse(server.renew("missing", "a", 5000, token));
        assertFalse(server.renew("r", "b", 5000, token));
        assertFalse(server.renew("r", "a", 5000, token + 1));
        clock.now += 5000;
        assertTrue(server.renew("r", "a", 5000, token));
        clock.now += 4900;
        assertNull(server.acquire("r", "b", 5000));
        clock.now += 200;
        assertFalse(server.renew("r", "a", 5000, token));
    }

    @Test
    @DisplayName("release checks owner and token")
    void releaseChecks() {
        DistributedLock.LockServer server = new DistributedLock.LockServer(new FakeClock());
        long token = server.acquire("r", "a", 5000);
        assertFalse(server.release("missing", "a", token));
        assertFalse(server.release("r", "b", token));
        assertFalse(server.release("r", "a", token + 1));
        assertTrue(server.release("r", "a", token));
        assertFalse(server.release("r", "a", token));
        assertEquals(tok(2), server.acquire("r", "b", 5000));
    }

    @Test
    @DisplayName("client acquire and release")
    void clientAcquireRelease() {
        DistributedLock.LockServer server = new DistributedLock.LockServer(new FakeClock());
        DistributedLock lock = new DistributedLock(server, "r", 5000, 60000);
        assertEquals(tok(1), lock.acquire(false, null));
        DistributedLock other = new DistributedLock(server, "r", 5000, 60000);
        assertNull(other.acquire(false, null));
        assertNull(other.acquire(true, 0L));
        assertTrue(lock.release());
        assertFalse(lock.release());
        assertEquals(tok(2), other.acquire(false, null));
        other.release();
    }

    /** Counts acquire calls so the polling rate of a blocking client can be pinned. */
    private static class CountingServer extends DistributedLock.LockServer {
        int calls = 0;
        int renewCalls = 0;

        @Override
        public boolean renew(String lockName, String clientId, long ttlMillis, long token) {
            renewCalls++;
            return super.renew(lockName, clientId, ttlMillis, token);
        }

        @Override
        public Long acquire(String lockName, String clientId, long ttlMillis, boolean wait) {
            calls++;
            return super.acquire(lockName, clientId, ttlMillis, wait);
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    // The tests below use the real clock with short intervals, so they depend on thread scheduling.

    @Test
    @DisplayName("the heartbeat keeps the lease alive past its ttl")
    void heartbeatKeepsLease() {
        DistributedLock.LockServer server = new DistributedLock.LockServer();
        DistributedLock lock = new DistributedLock(server, "r", 500, 100);
        Long token = lock.acquire(false, null);
        sleep(1200);
        assertEquals(token, lock.getToken());
        assertNull(server.acquire("r", "other", 5000));
        assertTrue(lock.release());
    }

    @Test
    @DisplayName("without a heartbeat the lease expires")
    void noHeartbeatExpires() {
        DistributedLock.LockServer server = new DistributedLock.LockServer();
        DistributedLock lock = new DistributedLock(server, "r", 300, 60000);
        lock.acquire(false, null);
        sleep(500);
        assertEquals(tok(2), server.acquire("r", "other", 5000));
        lock.release();
    }

    @Test
    @DisplayName("the heartbeat drops the token when the lease is lost")
    void heartbeatDropsLostLease() {
        DistributedLock.LockServer server = new DistributedLock.LockServer();
        DistributedLock lock = new DistributedLock(server, "r", 5000, 100);
        long held = lock.acquire(false, null);
        assertTrue(server.release("r", clientIdOf(lock), held));
        sleep(600);
        assertNull(lock.getToken());
        assertFalse(lock.release());
    }

    private static String clientIdOf(DistributedLock lock) {
        try {
            java.lang.reflect.Field f = DistributedLock.class.getDeclaredField("clientId");
            f.setAccessible(true);
            return (String) f.get(lock);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    @DisplayName("release stops the heartbeat and clears the token")
    void releaseClearsToken() {
        DistributedLock.LockServer server = new DistributedLock.LockServer();
        DistributedLock lock = new DistributedLock(server, "r", 5000, 100);
        lock.acquire(false, null);
        assertNotNull(lock.getToken());
        assertTrue(lock.release());
        assertNull(lock.getToken());
        assertFalse(lock.release());
    }

    @Test
    @DisplayName("a blocking acquire times out after the timeout")
    void blockingTimesOut() {
        DistributedLock.LockServer server = new DistributedLock.LockServer();
        server.acquire("r", "holder", 60000);
        DistributedLock lock = new DistributedLock(server, "r", 5000, 60000);
        long start = System.currentTimeMillis();
        assertNull(lock.acquire(true, 300L));
        long elapsed = System.currentTimeMillis() - start;
        assertTrue(elapsed >= 300, "elapsed " + elapsed);
        assertTrue(elapsed < 1500, "elapsed " + elapsed);
    }

    @Test
    @DisplayName("a blocking acquire without a timeout waits for the release")
    void blockingWaits() throws Exception {
        DistributedLock.LockServer server = new DistributedLock.LockServer();
        long held = server.acquire("r", "holder", 60000);
        Thread releaser = new Thread(() -> {
            sleep(300);
            server.release("r", "holder", held);
        });
        releaser.start();
        DistributedLock lock = new DistributedLock(server, "r", 5000, 60000);
        long start = System.currentTimeMillis();
        assertEquals(tok(2), lock.acquire(true, null));
        assertTrue(System.currentTimeMillis() - start >= 250);
        releaser.join();
        lock.release();
    }

    @Test
    @DisplayName("a blocking acquire polls about every tenth of a second")
    void pollsRate() {
        CountingServer server = new CountingServer();
        server.acquire("r", "holder", 60000);
        server.calls = 0;
        DistributedLock lock = new DistributedLock(server, "r", 5000, 60000);
        lock.acquire(true, 550L);
        assertTrue(server.calls >= 4, "calls " + server.calls);
        assertTrue(server.calls <= 8, "calls " + server.calls);
    }

    @Test
    @DisplayName("a non-blocking acquire asks the server once")
    void nonblockingOnce() {
        CountingServer server = new CountingServer();
        server.acquire("r", "holder", 60000);
        server.calls = 0;
        DistributedLock lock = new DistributedLock(server, "r", 5000, 60000);
        assertNull(lock.acquire(false, null));
        assertEquals(1, server.calls);
    }

    @Test
    @DisplayName("a reacquire replaces the heartbeat with the new token")
    void reacquireReplacesHeartbeat() {
        DistributedLock.LockServer server = new DistributedLock.LockServer();
        DistributedLock lock = new DistributedLock(server, "r", 500, 100);
        lock.acquire(false, null);
        Long second = lock.acquire(false, null);
        sleep(800);
        assertEquals(second, lock.getToken());
        lock.release();
    }

    private static java.util.Set<Thread> heartbeatThreads() {
        java.util.Set<Thread> found = new java.util.HashSet<>();
        for (Thread t : Thread.getAllStackTraces().keySet()) {
            if (t.isAlive() && t.isDaemon() && t.getName().startsWith("Thread-")) {
                found.add(t);
            }
        }
        return found;
    }

    /** Waits up to 10 seconds for the number of live heartbeat threads that were not in {@code before}. */
    private static boolean waitForNewThreads(java.util.Set<Thread> before, int expected) {
        for (int i = 0; i < 100; i++) {
            java.util.Set<Thread> now = heartbeatThreads();
            now.removeAll(before);
            if (now.size() == expected) {
                return true;
            }
            sleep(100);
        }
        java.util.Set<Thread> now = heartbeatThreads();
        now.removeAll(before);
        return now.size() == expected;
    }

    @Test
    @DisplayName("release stops the heartbeat thread")
    void releaseStopsHeartbeatThread() {
        java.util.Set<Thread> before = heartbeatThreads();
        DistributedLock lock = new DistributedLock(new DistributedLock.LockServer(), "r", 5000, 100);
        lock.acquire(false, null);
        assertTrue(waitForNewThreads(before, 1));
        assertTrue(lock.release());
        assertTrue(waitForNewThreads(before, 0));
    }

    @Test
    @DisplayName("a reacquire stops the previous heartbeat thread")
    void reacquireStopsPreviousThread() {
        java.util.Set<Thread> before = heartbeatThreads();
        DistributedLock lock = new DistributedLock(new DistributedLock.LockServer(), "r", 5000, 100);
        lock.acquire(false, null);
        lock.acquire(false, null);
        assertTrue(waitForNewThreads(before, 1));
        lock.release();
        assertTrue(waitForNewThreads(before, 0));
    }

    @Test
    @DisplayName("an interrupted blocking acquire returns null and keeps the interrupt flag")
    void interruptedAcquire() throws Exception {
        DistributedLock.LockServer server = new DistributedLock.LockServer();
        server.acquire("r", "holder", 60000);
        DistributedLock lock = new DistributedLock(server, "r", 5000, 60000);
        Object[] result = new Object[] {"unset", null};
        Thread worker = new Thread(() -> {
            result[0] = lock.acquire(true, null);
            result[1] = Thread.currentThread().isInterrupted();
        });
        worker.start();
        sleep(250);
        worker.interrupt();
        worker.join(2000);
        assertFalse(worker.isAlive());
        assertNull(result[0]);
        assertEquals(Boolean.TRUE, result[1]);
    }

    private static boolean getTokenFromAnotherThread(DistributedLock lock) throws Exception {
        Thread other = new Thread(lock::getToken);
        other.setDaemon(true);
        other.start();
        other.join(1000);
        return !other.isAlive();
    }

    @Test
    @DisplayName("getToken and release free the local lock for other threads")
    void localLockFreed() throws Exception {
        DistributedLock lock = new DistributedLock(new DistributedLock.LockServer(), "r", 5000, 60000);
        lock.acquire(false, null);
        assertNotNull(lock.getToken());
        assertTrue(getTokenFromAnotherThread(lock));
        assertTrue(lock.release());
        assertTrue(getTokenFromAnotherThread(lock));
        assertFalse(lock.release());
        assertTrue(getTokenFromAnotherThread(lock));
    }

    @Test
    @DisplayName("FencedStore methods are synchronized")
    void fencedStoreSynchronized() throws Exception {
        for (String name : new String[] {"write", "read", "highestToken"}) {
            boolean found = false;
            for (java.lang.reflect.Method m : DistributedLock.FencedStore.class.getDeclaredMethods()) {
                if (m.getName().equals(name)) {
                    found = true;
                    assertTrue(java.lang.reflect.Modifier.isSynchronized(m.getModifiers()), name);
                }
            }
            assertTrue(found, name);
        }
    }

    @Test
    @DisplayName("release after the lease was taken over returns false")
    void releaseAfterTakeover() {
        DistributedLock.LockServer server = new DistributedLock.LockServer();
        DistributedLock lock = new DistributedLock(server, "r", 300, 60000);
        lock.acquire(false, null);
        sleep(500);
        assertEquals(tok(2), server.acquire("r", "other", 5000));
        assertFalse(lock.release());
        assertNull(lock.getToken());
    }

    @Test
    @DisplayName("the first heartbeat waits a whole interval")
    void firstBeatWaitsAnInterval() {
        CountingServer server = new CountingServer();
        DistributedLock lock = new DistributedLock(server, "r", 5000, 600);
        lock.acquire(false, null);
        sleep(250);
        assertEquals(0, server.renewCalls);
        sleep(700);
        assertTrue(server.renewCalls >= 1, "renews " + server.renewCalls);
        lock.release();
    }

    @Test
    @DisplayName("the heartbeat renews about once per interval")
    void heartbeatRenewRate() {
        CountingServer server = new CountingServer();
        DistributedLock lock = new DistributedLock(server, "r", 5000, 300);
        lock.acquire(false, null);
        sleep(1000);
        lock.release();
        assertTrue(server.renewCalls >= 2, "renews " + server.renewCalls);
        assertTrue(server.renewCalls <= 5, "renews " + server.renewCalls);
    }
    private DistributedLock.LockServer server;
    private FakeClock clock;

    private void setUpQueue() {
        clock = new FakeClock();
        server = new DistributedLock.LockServer(clock, 10_000);
        server.acquire("r", "a", 5000);
    }

    @Test
    @DisplayName("a waiter joins the queue and a non-waiter does not")
    void joinsQueue() {
        setUpQueue();
        assertNull(server.acquire("r", "b", 5000, true));
        assertEquals(1, server.queueLength("r"));
        assertNull(server.acquire("r", "c", 5000));
        assertNull(server.acquire("r", "c", 5000, false));
        assertEquals(1, server.queueLength("r"));
    }

    @Test
    @DisplayName("repeat polling keeps a single place")
    void singlePlace() {
        setUpQueue();
        server.acquire("r", "b", 5000, true);
        server.acquire("r", "b", 5000, true);
        assertEquals(1, server.queueLength("r"));
    }

    @Test
    @DisplayName("only the queue head takes the freed lock")
    void headOnly() {
        setUpQueue();
        server.acquire("r", "b", 5000, true);
        server.acquire("r", "c", 5000, true);
        clock.now += 6000;
        assertNull(server.acquire("r", "c", 5000, true));
        assertNull(server.acquire("r", "d", 5000, true));
        assertEquals(tok(2), server.acquire("r", "b", 5000, true));
        assertEquals(2, server.queueLength("r"));
    }

    @Test
    @DisplayName("a latecomer cannot jump the queue even without waiting")
    void noJump() {
        setUpQueue();
        server.acquire("r", "b", 5000, true);
        clock.now += 6000;
        assertNull(server.acquire("r", "z", 5000));
        assertNull(server.acquire("r", "z", 5000, true));
        assertEquals(tok(2), server.acquire("r", "b", 5000));
    }

    @Test
    @DisplayName("the queue is served in arrival order")
    void arrivalOrder() {
        setUpQueue();
        for (String name : new String[] {"b", "c", "d"}) {
            server.acquire("r", name, 5000, true);
        }
        assertEquals(tok(2), tokenAfter("b"));
        assertEquals(tok(3), tokenAfter("c"));
        assertEquals(tok(4), tokenAfter("d"));
        assertEquals(0, server.queueLength("r"));
    }

    private Long tokenAfter(String name) {
        clock.now += 6000;
        return server.acquire("r", name, 5000, true);
    }

    @Test
    @DisplayName("a free lock with an empty queue is taken at once")
    void freeTakenAtOnce() {
        setUpQueue();
        clock.now += 6000;
        assertEquals(tok(2), server.acquire("r", "z", 5000, true));
        assertEquals(0, server.queueLength("r"));
    }

    @Test
    @DisplayName("the holder can reacquire ahead of the queue")
    void holderReacquires() {
        setUpQueue();
        server.acquire("r", "b", 5000, true);
        assertEquals(tok(2), server.acquire("r", "a", 5000, true));
        assertEquals(1, server.queueLength("r"));
    }

    @Test
    @DisplayName("queues are per lock")
    void perLock() {
        setUpQueue();
        server.acquire("r", "b", 5000, true);
        assertEquals(tok(2), server.acquire("other", "c", 5000, true));
        assertEquals(0, server.queueLength("other"));
        assertEquals(1, server.queueLength("r"));
    }

    @Test
    @DisplayName("a stale waiter is dropped after the queue timeout")
    void staleDropped() {
        setUpQueue();
        server.acquire("r", "b", 5000, true);
        clock.now += 9999;
        assertEquals(1, server.queueLength("r"));
        clock.now += 1;
        assertEquals(0, server.queueLength("r"));
    }

    @Test
    @DisplayName("polling refreshes a waiter and keeps its place")
    void pollingRefreshes() {
        setUpQueue();
        long held = server.acquire("r", "a", 1_000_000);
        server.acquire("r", "b", 5000, true);
        server.acquire("r", "c", 5000, true);
        for (int i = 0; i < 3; i++) {
            clock.now += 6000;
            server.acquire("r", "c", 5000, true);
            server.acquire("r", "b", 5000, true);
        }
        assertEquals(2, server.queueLength("r"));
        assertTrue(server.release("r", "a", held));
        assertNull(server.acquire("r", "c", 5000, true));
        assertEquals(tok(3), server.acquire("r", "b", 5000, true));
    }

    @Test
    @DisplayName("a dead head does not block the next waiter")
    void deadHead() {
        setUpQueue();
        server.acquire("r", "b", 5000, true);
        clock.now += 6000;
        assertNull(server.acquire("r", "c", 5000, true));
        clock.now += 6000;
        assertEquals(tok(2), server.acquire("r", "c", 5000, true));
    }

    @Test
    @DisplayName("cancel removes a waiter")
    void cancelRemoves() {
        setUpQueue();
        server.acquire("r", "b", 5000, true);
        server.acquire("r", "c", 5000, true);
        assertTrue(server.cancel("r", "b"));
        assertFalse(server.cancel("r", "b"));
        assertFalse(server.cancel("r", "nobody"));
        assertFalse(server.cancel("elsewhere", "c"));
        assertEquals(1, server.queueLength("r"));
        clock.now += 6000;
        assertEquals(tok(2), server.acquire("r", "c", 5000, true));
    }

    @Test
    @DisplayName("cancel of an expired waiter is false")
    void cancelExpired() {
        setUpQueue();
        server.acquire("r", "b", 5000, true);
        clock.now += 10_000;
        assertFalse(server.cancel("r", "b"));
    }

    @Test
    @DisplayName("queue timeout must be positive")
    void timeoutValidation() {
        clock = new FakeClock();
        assertEquals("queue_timeout must be > 0", messageOf(() -> new DistributedLock.LockServer(clock, 0)));
        assertEquals("queue_timeout must be > 0", messageOf(() -> new DistributedLock.LockServer(clock, -1)));
        assertNotNull(new DistributedLock.LockServer(clock, 1));
    }

    @Test
    @DisplayName("default queue timeout is five seconds")
    void defaultTimeout() {
        clock = new FakeClock();
        DistributedLock.LockServer defaults = new DistributedLock.LockServer(clock);
        defaults.acquire("r", "a", 100_000);
        defaults.acquire("r", "b", 5000, true);
        clock.now += 4999;
        assertEquals(1, defaults.queueLength("r"));
        clock.now += 1;
        assertEquals(0, defaults.queueLength("r"));
    }

    @Test
    @DisplayName("a blocking client that times out leaves the queue")
    void clientTimeoutLeaves() {
        setUpQueue();
        DistributedLock waiter = new DistributedLock(server, "r", 5000, 60000);
        assertNull(waiter.acquire(true, 0L));
        assertEquals(0, server.queueLength("r"));
    }

    @Test
    @DisplayName("a non-blocking client never queues")
    void nonblockingNeverQueues() {
        setUpQueue();
        DistributedLock client = new DistributedLock(server, "r", 5000, 60000);
        assertNull(client.acquire(false, null));
        assertEquals(0, server.queueLength("r"));
    }

    private static boolean callFromAnotherThread(Runnable action) throws Exception {
        Thread other = new Thread(action);
        other.setDaemon(true);
        other.start();
        other.join(1000);
        return !other.isAlive();
    }

    @Test
    @DisplayName("every server method frees the server lock for other threads")
    void serverLockFreed() throws Exception {
        DistributedLock.LockServer s = new DistributedLock.LockServer(new FakeClock(), 10_000);
        long token = s.acquire("r", "a", 5000);
        assertNull(s.acquire("r", "b", 5000, true));
        assertTrue(callFromAnotherThread(() -> s.queueLength("r")));
        assertTrue(s.cancel("r", "b"));
        assertTrue(callFromAnotherThread(() -> s.queueLength("r")));
        assertTrue(s.renew("r", "a", 5000, token));
        assertTrue(callFromAnotherThread(() -> s.queueLength("r")));
        assertTrue(s.release("r", "a", token));
        assertTrue(callFromAnotherThread(() -> s.queueLength("r")));
        assertTrue(callFromAnotherThread(() -> s.acquire("r", "c", 5000, true)));
        assertTrue(callFromAnotherThread(() -> s.cancel("r", "zz")));
    }

    @Test
    @DisplayName("an expired holder cannot jump ahead of a queued waiter")
    void expiredHolderCannotJump() {
        clock = new FakeClock();
        DistributedLock.LockServer s = new DistributedLock.LockServer(clock, 10_000);
        s.acquire("r", "a", 5000);
        s.acquire("r", "b", 5000, true);
        clock.now += 6000;
        assertNull(s.acquire("r", "a", 5000));
        assertNull(s.acquire("r", "a", 5000, true));
        assertEquals(tok(2), s.acquire("r", "b", 5000, true));
    }

    @Test
    @DisplayName("both constructors default the queue timeout to five seconds")
    void defaultTimeoutBothConstructors() throws Exception {
        java.lang.reflect.Field f = DistributedLock.LockServer.class.getDeclaredField("queueTimeoutMillis");
        f.setAccessible(true);
        assertEquals(5000L, f.getLong(new DistributedLock.LockServer()));
        assertEquals(5000L, f.getLong(new DistributedLock.LockServer(new FakeClock())));
        assertEquals(1234L, f.getLong(new DistributedLock.LockServer(new FakeClock(), 1234)));
    }

    private static void waitForQueue(DistributedLock.LockServer s, int expected) {
        for (int i = 0; i < 100 && s.queueLength("r") != expected; i++) {
            sleep(20);
        }
        assertEquals(expected, s.queueLength("r"));
    }

    @Test
    @DisplayName("blocking clients wait in the server queue in order")
    void blockingClientsQueueInOrder() throws Exception {
        DistributedLock.LockServer s = new DistributedLock.LockServer(System::currentTimeMillis, 10_000);
        long holder = s.acquire("r", "holder", 60000);
        DistributedLock first = new DistributedLock(s, "r", 5000, 60000);
        DistributedLock second = new DistributedLock(s, "r", 5000, 60000);
        Long[] results = new Long[2];
        Thread a = new Thread(() -> results[0] = first.acquire(true, 2000L));
        Thread b = new Thread(() -> results[1] = second.acquire(true, 1200L));
        a.start();
        waitForQueue(s, 1);
        b.start();
        waitForQueue(s, 2);
        assertTrue(s.release("r", "holder", holder));
        a.join(3000);
        b.join(3000);
        assertEquals(tok(2), results[0]);
        assertNull(results[1]);
        assertEquals(0, s.queueLength("r"));
        first.release();
    }

    @Test
    @DisplayName("the head is removed from the queue when it takes the lock")
    void headRemovedOnTake() {
        clock = new FakeClock();
        DistributedLock.LockServer s = new DistributedLock.LockServer(clock, 10_000);
        long first = s.acquire("r", "a", 5000);
        s.acquire("r", "b", 5000, true);
        s.acquire("r", "c", 5000, true);
        clock.now += 6000;
        Long token = s.acquire("r", "b", 5000, true);
        assertEquals(tok(first + 1), token);
        assertEquals(1, s.queueLength("r"));
        assertNull(s.acquire("r", "c", 5000, true));
        assertTrue(s.release("r", "b", token));
        assertEquals(tok(token + 1), s.acquire("r", "c", 5000, true));
        assertEquals(0, s.queueLength("r"));
    }
}

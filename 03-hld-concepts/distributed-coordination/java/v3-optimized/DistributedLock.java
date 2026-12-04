package v3optimized;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Lease lock server with a fair FIFO wait queue, plus the v2 fencing store.
 *
 * <p>v2 added {@link FencedStore}, which refuses writes that carry a stale fencing token. v3 adds
 * fairness: a client that waits for a held lock joins a queue on the server, and when the lock frees
 * up only the client at the head may take it, so a late arrival cannot jump ahead of clients that
 * have waited longer. A waiter that stops polling for {@code queueTimeoutMillis} is dropped, so a
 * crashed waiter cannot block the line.
 */
public class DistributedLock {

    /** Key-value store that rejects writes carrying a stale fencing token. */
    public static class FencedStore {
        private final Map<String, String> values = new java.util.HashMap<>();
        private final Map<String, Long> highest = new java.util.HashMap<>();

        /** Stores {@code value} unless {@code token} is older than the newest token seen for {@code key}. */
        public synchronized boolean write(String key, long token, String value) {
            if (key == null) {
                throw new IllegalArgumentException("key must be a string");
            }
            if (token < 1) {
                throw new IllegalArgumentException("token must be a positive int");
            }
            if (token < highest.getOrDefault(key, 0L)) {
                return false;
            }
            highest.put(key, token);
            values.put(key, value);
            return true;
        }

        public synchronized String read(String key) {
            return values.get(key);
        }

        public synchronized long highestToken(String key) {
            return highest.getOrDefault(key, 0L);
        }
    }

    public static class LockServer {
        private static class LockInfo {
            String owner;
            long token;
            long expiresAt;

            LockInfo(String owner, long token, long expiresAt) {
                this.owner = owner;
                this.token = token;
                this.expiresAt = expiresAt;
            }
        }

        private final Map<String, LockInfo> locks = new ConcurrentHashMap<>();
        private long fencingToken = 0;
        private final ReentrantLock serverLock = new ReentrantLock();
        private final LongSupplier clock;

        private final long queueTimeoutMillis;
        private final Map<String, List<Waiter>> queues = new java.util.HashMap<>();

        private static class Waiter {
            final String clientId;
            long lastSeen;

            Waiter(String clientId, long lastSeen) {
                this.clientId = clientId;
                this.lastSeen = lastSeen;
            }
        }

        public LockServer() {
            this(System::currentTimeMillis, 5000);
        }

        public LockServer(LongSupplier clock) {
            this(clock, 5000);
        }

        public LockServer(LongSupplier clock, long queueTimeoutMillis) {
            if (queueTimeoutMillis <= 0) {
                throw new IllegalArgumentException("queue_timeout must be > 0");
            }
            this.clock = clock;
            this.queueTimeoutMillis = queueTimeoutMillis;
        }

        /** The wait queue for a lock with the waiters that stopped polling removed. Call with serverLock held. */
        private List<Waiter> liveQueue(String lockName, long now) {
            List<Waiter> queue = new ArrayList<>();
            List<Waiter> stored = queues.get(lockName);
            if (stored != null) {
                for (Waiter w : stored) {
                    if (now - w.lastSeen < queueTimeoutMillis) {
                        queue.add(w);
                    }
                }
            }
            if (queue.isEmpty()) {
                queues.remove(lockName);
            } else {
                queues.put(lockName, queue);
            }
            return queue;
        }

        public Long acquire(String lockName, String clientId, long ttlMillis) {
            return acquire(lockName, clientId, ttlMillis, false);
        }

        /** Takes the lock. With {@code wait} true a refused client joins the queue and keeps its place. */
        public Long acquire(String lockName, String clientId, long ttlMillis, boolean wait) {
            serverLock.lock();
            try {
                long now = clock.getAsLong();
                List<Waiter> queue = liveQueue(lockName, now);
                LockInfo info = locks.get(lockName);
                boolean live = info != null && info.expiresAt > now;
                boolean mine = live && info.owner.equals(clientId);
                boolean atHead = !queue.isEmpty() && queue.get(0).clientId.equals(clientId);
                if (!mine && (live || (!queue.isEmpty() && !atHead))) {
                    if (wait) {
                        boolean found = false;
                        for (Waiter w : queue) {
                            if (w.clientId.equals(clientId)) {
                                w.lastSeen = now;
                                found = true;
                                break;
                            }
                        }
                        if (!found) {
                            queues.computeIfAbsent(lockName, k -> new ArrayList<>()).add(new Waiter(clientId, now));
                        }
                    }
                    return null;
                }
                if (atHead) {
                    queue.remove(0);
                    liveQueue(lockName, now);
                }

                fencingToken++;
                long token = fencingToken;

                locks.put(lockName, new LockInfo(clientId, token, now + ttlMillis));
                return token;
            } finally {
                serverLock.unlock();
            }
        }

        /** Leaves the wait queue. Returns true when the client was waiting. */
        public boolean cancel(String lockName, String clientId) {
            serverLock.lock();
            try {
                List<Waiter> before = liveQueue(lockName, clock.getAsLong());
                List<Waiter> after = new ArrayList<>();
                for (Waiter w : before) {
                    if (!w.clientId.equals(clientId)) {
                        after.add(w);
                    }
                }
                if (after.isEmpty()) {
                    queues.remove(lockName);
                } else {
                    queues.put(lockName, after);
                }
                return after.size() != before.size();
            } finally {
                serverLock.unlock();
            }
        }

        public int queueLength(String lockName) {
            serverLock.lock();
            try {
                return liveQueue(lockName, clock.getAsLong()).size();
            } finally {
                serverLock.unlock();
            }
        }

        public boolean renew(String lockName, String clientId, long ttlMillis, long token) {
            serverLock.lock();
            try {
                long now = clock.getAsLong();
                if (!locks.containsKey(lockName)) {
                    return false;
                }

                LockInfo info = locks.get(lockName);
                if (!info.owner.equals(clientId) || info.token != token) {
                    return false;
                }

                if (info.expiresAt < now) {
                    return false; // Expired, need to re-acquire
                }

                info.expiresAt = now + ttlMillis;
                return true;
            } finally {
                serverLock.unlock();
            }
        }

        public boolean release(String lockName, String clientId, long token) {
            serverLock.lock();
            try {
                if (!locks.containsKey(lockName)) {
                    return false;
                }

                LockInfo info = locks.get(lockName);
                if (!info.owner.equals(clientId) || info.token != token) {
                    return false;
                }

                locks.remove(lockName);
                return true;
            } finally {
                serverLock.unlock();
            }
        }
    }

    private final LockServer server;
    private final String lockName;
    private final String clientId;
    private final long ttlMillis;
    private final long heartbeatIntervalMillis;

    private Long token = null;
    private ScheduledExecutorService heartbeatExecutor;
    private final ReentrantLock localLock = new ReentrantLock();

    public DistributedLock(LockServer server, String lockName, long ttlMillis, long heartbeatIntervalMillis) {
        this.server = server;
        this.lockName = lockName;
        this.clientId = UUID.randomUUID().toString();
        this.ttlMillis = ttlMillis;
        this.heartbeatIntervalMillis = heartbeatIntervalMillis;
    }

    public Long acquire(boolean blocking, Long timeoutMillis) {
        long startTime = System.currentTimeMillis();
        while (true) {
            Long acquiredToken = server.acquire(lockName, clientId, ttlMillis, blocking);
            if (acquiredToken != null) {
                localLock.lock();
                try {
                    this.token = acquiredToken;
                    startHeartbeat();
                    return this.token;
                } finally {
                    localLock.unlock();
                }
            }

            if (!blocking) {
                return null;
            }

            if (timeoutMillis != null && (System.currentTimeMillis() - startTime >= timeoutMillis)) {
                server.cancel(lockName, clientId);
                return null;
            }

            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
    }

    private void startHeartbeat() {
        if (heartbeatExecutor != null && !heartbeatExecutor.isShutdown()) {
            heartbeatExecutor.shutdownNow();
        }
        heartbeatExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r);
            t.setDaemon(true);
            return t;
        });

        heartbeatExecutor.scheduleAtFixedRate(() -> {
            localLock.lock();
            try {
                if (token == null) {
                    return;
                }
                boolean success = server.renew(lockName, clientId, ttlMillis, token);
                if (!success) {
                    token = null; // Lost lease
                }
            } finally {
                localLock.unlock();
            }
        }, heartbeatIntervalMillis, heartbeatIntervalMillis, TimeUnit.MILLISECONDS);
    }

    public boolean release() {
        localLock.lock();
        try {
            if (token == null) {
                return false;
            }

            if (heartbeatExecutor != null) {
                heartbeatExecutor.shutdownNow();
            }

            boolean success = server.release(lockName, clientId, token);
            token = null;
            return success;
        } finally {
            localLock.unlock();
        }
    }

    public Long getToken() {
        localLock.lock();
        try {
            return token;
        } finally {
            localLock.unlock();
        }
    }
}

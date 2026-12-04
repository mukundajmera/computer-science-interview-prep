package v2extended;

import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Lease lock server and client with a fencing-token check at the resource.
 *
 * <p>v1 hands out a fencing token with every lock, but nothing checks it. v2 adds {@link FencedStore},
 * a resource that remembers the highest token it has seen and refuses a write that carries an older
 * one, so a client whose lease expired (a long pause, say) cannot overwrite data written by the new
 * holder. {@link LockServer} also takes a clock, so expiry can be tested without sleeping.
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

        public LockServer() {
            this(System::currentTimeMillis);
        }

        public LockServer(LongSupplier clock) {
            this.clock = clock;
        }

        public Long acquire(String lockName, String clientId, long ttlMillis) {
            serverLock.lock();
            try {
                long now = clock.getAsLong();
                if (locks.containsKey(lockName)) {
                    LockInfo info = locks.get(lockName);
                    if (info.expiresAt > now && !info.owner.equals(clientId)) {
                        return null; // Held by someone else
                    }
                }

                fencingToken++;
                long token = fencingToken;

                locks.put(lockName, new LockInfo(clientId, token, now + ttlMillis));
                return token;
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
            Long acquiredToken = server.acquire(lockName, clientId, ttlMillis);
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

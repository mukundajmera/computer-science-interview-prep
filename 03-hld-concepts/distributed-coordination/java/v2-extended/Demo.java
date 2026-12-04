package v2extended;

public class Demo {
    public static void main(String[] args) throws InterruptedException {
        DistributedLock.LockServer server = new DistributedLock.LockServer();

        System.out.println("Client 1 trying to acquire lock...");
        DistributedLock lock1 = new DistributedLock(server, "my-resource", 5000, 2000);
        Long token1 = lock1.acquire(true, null);
        System.out.println("Client 1 acquired lock with token: " + token1);

        System.out.println("Client 2 trying to acquire lock (non-blocking)...");
        DistributedLock lock2 = new DistributedLock(server, "my-resource", 5000, 2000);
        Long token2 = lock2.acquire(false, null);
        System.out.println("Client 2 acquired lock: " + (token2 != null));

        System.out.println("Client 1 releasing lock...");
        lock1.release();

        System.out.println("Client 2 trying to acquire lock again...");
        token2 = lock2.acquire(true, null);
        System.out.println("Client 2 acquired lock with token: " + token2);

        lock2.release();

        long[] now = {0};
        DistributedLock.LockServer clocked = new DistributedLock.LockServer(() -> now[0]);
        DistributedLock.FencedStore store = new DistributedLock.FencedStore();
        long oldToken = clocked.acquire("report", "client-a", 100);
        now[0] = 200;
        long newToken = clocked.acquire("report", "client-b", 5000);
        System.out.println("old token " + oldToken + " new token " + newToken);
        System.out.println("new holder writes: " + store.write("report", newToken, "from b"));
        System.out.println("stale holder writes: " + store.write("report", oldToken, "from a"));
        System.out.println("stored: " + store.read("report"));
    }
}

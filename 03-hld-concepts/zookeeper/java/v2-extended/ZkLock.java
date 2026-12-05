import java.util.List;

/**
 * Fair distributed lock on a tiny ZooKeeper simulator.
 * Each waiter creates an ephemeral sequential znode under the lock path. The lowest sequence number holds the
 * lock. Every other waiter watches only the znode just before its own, so a release wakes one successor, not
 * all of them. If a waiter in the middle leaves, its successor is woken, looks again, and watches the next
 * znode before it. Single-threaded: callbacks run inside the call that causes them.
 */
public class ZkLock {
    private final SimZk zk;
    private final String lockPath;
    private final String session;
    private String node = null;
    private boolean held = false;

    public ZkLock(SimZk zk, String lockPath, String session) {
        this.zk = zk;
        this.lockPath = lockPath;
        this.session = session;
        if (!zk.has(lockPath)) {
            zk.create(lockPath);
        }
    }

    public String node() {
        return node;
    }

    public boolean isHeld() {
        return held;
    }

    /** Join the queue. Returns true if the lock is held at once; otherwise it is taken later, on a release. */
    public boolean acquire() {
        if (node != null) {
            throw new IllegalStateException("already acquiring or holding");
        }
        node = zk.create(lockPath + "/l_", session, true);
        check();
        return held;
    }

    /** Leave the queue, whether waiting or holding. Safe to call twice. */
    public void release() {
        if (node != null) {
            String old = node;
            node = null;
            held = false;
            zk.delete(old);
        }
    }

    private void check() {
        if (node == null) {
            return;
        }
        List<String> names = zk.children(lockPath);
        String mine = node.substring(node.lastIndexOf('/') + 1);
        int index = names.indexOf(mine);
        if (index == 0) {
            held = true;
            return;
        }
        String predecessor = lockPath + "/" + names.get(index - 1);
        if (!zk.exists(predecessor, this::check)) {
            check();
        }
    }
}

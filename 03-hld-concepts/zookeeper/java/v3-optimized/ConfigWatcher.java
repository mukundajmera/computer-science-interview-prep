import java.util.function.BiConsumer;

/**
 * Configuration znode watcher that re-arms its one-shot watch and never reports a version twice.
 * ZooKeeper watches fire once. A watcher that re-reads the node while it re-arms the watch cannot miss a change
 * that lands between the trigger and the next read. A deleted node reports (null, -1), and the watch stays on
 * the path so a re-created node is noticed. Each callback carries the node version, so duplicates are dropped.
 * Single-threaded: callbacks run inside the call that causes them.
 */
public class ConfigWatcher {
    private final SimZk zk;
    private final String path;
    private final BiConsumer<String, Integer> onChange;
    private boolean running = false;
    private Integer lastVersion = null;
    private String lastData = null;

    public ConfigWatcher(SimZk zk, String path, BiConsumer<String, Integer> onChange) {
        this.zk = zk;
        this.path = path;
        this.onChange = onChange;
    }

    public void start() {
        if (running) {
            throw new IllegalStateException("already started");
        }
        running = true;
        refresh();
    }

    /** Stop reporting and forget the last reported value, so a later start() reports the current state. */
    public void stop() {
        running = false;
        lastVersion = null;
        lastData = null;
    }

    public Integer lastVersion() {
        return lastVersion;
    }

    public String lastData() {
        return lastData;
    }

    /** Read the node, re-arm the watch, and report the value unless this version was already reported. */
    public void refresh() {
        if (!running) {
            return;
        }
        SimZk.Stat found = zk.get(path, this::refresh);
        String data = found == null ? null : found.data;
        int version = found == null ? -1 : found.version;
        if (lastVersion == null || lastVersion != version) {
            lastVersion = version;
            lastData = data;
            onChange.accept(data, version);
        }
    }
}

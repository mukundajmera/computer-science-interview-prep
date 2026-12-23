import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class ConfigWatcherTest {

    @Test
    public void testNormalConfigUpdate() {
        SimZk zk = new SimZk();
        zk.create("/test", "initial");
        List<String> results = new ArrayList<>();
        
        ConfigWatcher watcher = new ConfigWatcher(zk, "/test", (data, version) -> {
            results.add(data + ":" + version);
        });
        
        watcher.start();
        zk.set("/test", "updated");
        
        Assertions.assertEquals(2, results.size());
        Assertions.assertEquals("initial:0", results.get(0));
        Assertions.assertEquals("updated:1", results.get(1));
    }

    @Test
    public void testEdgeCaseDeletedNode() {
        SimZk zk = new SimZk();
        List<String> results = new ArrayList<>();
        
        ConfigWatcher watcher = new ConfigWatcher(zk, "/missing", (data, version) -> {
            results.add(data + ":" + version);
        });
        
        watcher.start();
        
        Assertions.assertEquals(1, results.size());
        Assertions.assertEquals("null:-1", results.get(0));
        Assertions.assertEquals(-1, watcher.lastVersion());
    }

    @Test
    public void testErrorOnDoubleStart() {
        SimZk zk = new SimZk();
        ConfigWatcher watcher = new ConfigWatcher(zk, "/test", (data, version) -> {});
        
        watcher.start();
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            watcher.start();
        });
    }
}

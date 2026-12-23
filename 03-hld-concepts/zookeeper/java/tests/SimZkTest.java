import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class SimZkTest {

    @Test
    public void testCreateAndSetUpdatesVersion() {
        SimZk zk = new SimZk();
        zk.create("/test", "data1");
        int newVersion = zk.set("/test", "data2");
        
        SimZk.Stat stat = zk.get("/test", null);
        Assertions.assertEquals(1, newVersion);
        Assertions.assertEquals(1, stat.version);
        Assertions.assertEquals("data2", stat.data);
    }

    @Test
    public void testGetNonExistentNodeReturnsNull() {
        SimZk zk = new SimZk();
        SimZk.Stat stat = zk.get("/missing", null);
        Assertions.assertNull(stat);
    }

    @Test
    public void testCreateDuplicateNodeThrowsException() {
        SimZk zk = new SimZk();
        zk.create("/exists", "data");
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            zk.create("/exists", "other");
        });
    }
}

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class ResumableConnectionManagerTest {

    @Test
    public void testNormalPublishAndResume() {
        ResumableConnectionManager manager = new ResumableConnectionManager(5);
        manager.publish("room1", "msg1");
        manager.publish("room1", "msg2");
        
        ResumableConnectionManager.Resume resume = manager.connect("room1", "user1", 0);
        
        Assertions.assertEquals(2, resume.messages.size());
        Assertions.assertEquals("msg1", resume.messages.get(0).text);
        Assertions.assertEquals(false, resume.gap);
    }

    @Test
    public void testGapDetectionWhenHistoryLimitExceeded() {
        // Limit is 1, so publishing 2 messages will drop the first one
        ResumableConnectionManager manager = new ResumableConnectionManager(1);
        manager.publish("room1", "msg1");
        manager.publish("room1", "msg2");
        
        // Requesting from 0, but msg1 is gone
        ResumableConnectionManager.Resume resume = manager.connect("room1", "user1", 0);
        
        Assertions.assertEquals(1, resume.messages.size());
        Assertions.assertEquals("msg2", resume.messages.get(0).text);
        Assertions.assertEquals(true, resume.gap);
    }

    @Test
    public void testInvalidLastSeqThrowsException() {
        ResumableConnectionManager manager = new ResumableConnectionManager(5);
        manager.publish("room1", "msg1");
        
        // Requesting a sequence higher than the latest (1)
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            manager.connect("room1", "user1", 5);
        });
        
        // Requesting negative sequence
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            manager.connect("room1", "user1", -1);
        });
    }
}

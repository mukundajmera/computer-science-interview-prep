import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;

/**
 * Tests for Bridge Pattern implementations.
 */
public class BridgeTest {

    @Test
    @DisplayName("Remote should control device through bridge interface")
    void testRemoteControlsDevice() {
        Radio radio = new Radio();
        AdvancedRemote remote = new AdvancedRemote(radio);

        remote.togglePower();
        remote.mute();

        assertTrue(radio.isOn());
    }
}

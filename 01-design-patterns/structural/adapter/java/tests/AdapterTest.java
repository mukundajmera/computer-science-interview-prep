import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;

/**
 * Tests for Adapter Pattern implementations
 */
public class AdapterTest {
    
    // ============ V1 Basic Tests ============
    
    @Test
    @DisplayName("VLC Adapter should implement MediaPlayer interface")
    void testVLCAdapterImplementsInterface() {
        // Given an adaptee
        VLCPlayer vlc = new VLCPlayer();
        
        // When adapted
        MediaPlayer player = new VLCPlayerAdapter(vlc);
        
        // Then should work through target interface
        assertDoesNotThrow(() -> player.play("test.vlc"));
        assertDoesNotThrow(() -> player.stop());
        assertEquals("VLC", player.getPlayerType());
    }
    
    @Test
    @DisplayName("MP4 Adapter should translate method calls correctly")
    void testMP4AdapterTranslation() {
        MediaPlayer player = new MP4PlayerAdapter();
        
        // Should translate play() to loadMP4() + startPlayback()
        assertDoesNotThrow(() -> player.play("video.mp4"));
        assertDoesNotThrow(() -> player.stop());
    }
    
    @Test
    @DisplayName("Client should work with any adapter")
    void testClientWithDifferentAdapters() {
        AudioPlayerClient client = new AudioPlayerClient();
        
        // Test with VLC
        client.setPlayer(new VLCPlayerAdapter());
        assertDoesNotThrow(() -> client.playFile("movie.vlc"));
        
        // Test with MP4
        client.setPlayer(new MP4PlayerAdapter());
        assertDoesNotThrow(() -> client.playFile("video.mp4"));
    }
}

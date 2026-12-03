import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Facade Pattern implementations.
 */
public class FacadeTest {

    @Test
    @DisplayName("Home theater facade should expose simple movie workflow")
    void testHomeTheaterFacadeWorkflow() {
        HomeTheaterFacade theater = new HomeTheaterFacade(
            new DVDPlayer(),
            new Projector(),
            new SoundSystem(),
            new Lights()
        );

        assertDoesNotThrow(() -> theater.watchMovie("Inception"));
        assertDoesNotThrow(theater::endMovie);
    }
}

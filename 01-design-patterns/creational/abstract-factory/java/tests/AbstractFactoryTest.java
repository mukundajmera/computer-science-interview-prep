import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

public class AbstractFactoryTest {

    @Test
    @DisplayName("WindowsFactory creates Windows components with expected behaviors")
    void testWindowsFactoryCreatesWindowsComponents() {
        GUIFactory factory = new WindowsFactory();
        Button button = factory.createButton();
        Checkbox checkbox = factory.createCheckbox();
        TextField textField = factory.createTextField();

        assertNotNull(button);
        assertNotNull(checkbox);
        assertNotNull(textField);

        assertDoesNotThrow(() -> button.render());
        assertDoesNotThrow(() -> button.onClick());

        assertFalse(checkbox.isChecked());
        checkbox.toggle();
        assertTrue(checkbox.isChecked());

        textField.setValue("test-value");
        assertEquals("test-value", textField.getValue());
    }

    @Test
    @DisplayName("MacFactory creates Mac components with expected behaviors")
    void testMacFactoryCreatesMacComponents() {
        GUIFactory factory = new MacFactory();
        Button button = factory.createButton();
        Checkbox checkbox = factory.createCheckbox();
        TextField textField = factory.createTextField();

        assertNotNull(button);
        assertNotNull(checkbox);
        assertNotNull(textField);

        assertDoesNotThrow(() -> button.render());
        assertDoesNotThrow(() -> button.onClick());

        assertFalse(checkbox.isChecked());
        checkbox.toggle();
        assertTrue(checkbox.isChecked());

        textField.setValue("mac-value");
        assertEquals("mac-value", textField.getValue());
    }

    @Test
    @DisplayName("GUIFactoryProvider correctly resolves OS factories and rejects invalid OS")
    void testGUIFactoryProviderResolvesOS() {
        GUIFactory winFactory = GUIFactoryProvider.getFactory("windows");
        assertTrue(winFactory instanceof WindowsFactory);

        GUIFactory macFactory = GUIFactoryProvider.getFactory("mac");
        assertTrue(macFactory instanceof MacFactory);

        assertThrows(IllegalArgumentException.class, () -> GUIFactoryProvider.getFactory("unsupported_os"));
    }
}

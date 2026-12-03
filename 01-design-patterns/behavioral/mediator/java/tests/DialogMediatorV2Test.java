import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import mediator.v2.DialogMediatorDemo.*;

/**
 * Tests for the v2-variant dialog mediator.
 */
public class DialogMediatorV2Test {

    private void fill(AuthenticationDialogMediator dialog) {
        dialog.getUsernameBox().setText("alice");
        dialog.getPasswordBox().setText("secret");
        dialog.getTermsCheckbox().setChecked(true);
    }

    @Test
    @DisplayName("Submit is enabled only when every field is valid")
    void testSubmitEnabledOnlyWhenAllValid() {
        AuthenticationDialogMediator dialog = new AuthenticationDialogMediator();
        assertFalse(dialog.getSubmitButton().isEnabled());
        dialog.getUsernameBox().setText("alice");
        assertFalse(dialog.getSubmitButton().isEnabled());
        dialog.getPasswordBox().setText("secret");
        assertFalse(dialog.getSubmitButton().isEnabled());
        dialog.getTermsCheckbox().setChecked(true);
        assertTrue(dialog.getSubmitButton().isEnabled());
    }

    @Test
    @DisplayName("Click submits and clearing a field disables the button again")
    void testClickSubmitsAndClearDisables() {
        AuthenticationDialogMediator dialog = new AuthenticationDialogMediator();
        fill(dialog);
        dialog.getSubmitButton().click();
        assertTrue(dialog.isSubmitted());
        dialog.getUsernameBox().setText("");
        assertFalse(dialog.getSubmitButton().isEnabled());
    }

    @Test
    @DisplayName("Click on a disabled button does not submit")
    void testClickOnDisabledButtonDoesNotSubmit() {
        AuthenticationDialogMediator dialog = new AuthenticationDialogMediator();
        dialog.getSubmitButton().click();
        assertFalse(dialog.isSubmitted());
    }

    @Test
    @DisplayName("Whitespace-only and null text count as empty")
    void testWhitespaceAndNullCountAsEmpty() {
        AuthenticationDialogMediator dialog = new AuthenticationDialogMediator();
        fill(dialog);
        dialog.getPasswordBox().setText("   ");
        assertFalse(dialog.getSubmitButton().isEnabled());
        dialog.getPasswordBox().setText(null);
        assertEquals("", dialog.getPasswordBox().getText());
        assertFalse(dialog.getSubmitButton().isEnabled());
    }
}

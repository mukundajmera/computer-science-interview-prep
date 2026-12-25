import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class TokenVaultTest {

    @Test
    public void testTokenizeAndGetLast4NormalCase() {
        TokenVault vault = new TokenVault();
        String cardNumber = "1234567812345678";
        String token = vault.tokenize(cardNumber);
        
        Assertions.assertNotNull(token);
        Assertions.assertEquals("5678", vault.getLast4(token));
        Assertions.assertTrue(vault.isActive(token));
    }

    @Test
    public void testTokenizeWithShortInputThrowsException() {
        TokenVault vault = new TokenVault();
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            vault.tokenize("123");
        });
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            vault.tokenize(null);
        });
    }

    @Test
    public void testRevokeTokenMakesItInactive() {
        TokenVault vault = new TokenVault();
        String token = vault.tokenize("1111222233334444");
        
        boolean revoked = vault.revoke(token);
        
        Assertions.assertTrue(revoked);
        Assertions.assertFalse(vault.isActive(token));
        Assertions.assertNull(vault.getLast4(token));
    }
}

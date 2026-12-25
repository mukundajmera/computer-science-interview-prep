import java.util.HashMap;
import java.util.Map;

/**
 * PCI-isolating token vault storing only masked last-4 digits (v3-optimized).
 */
public class TokenVault {
    private static final class VaultRecord {
        final String token;
        final String last4;
        boolean active = true;

        VaultRecord(String token, String last4) {
            this.token = token;
            this.last4 = last4;
        }
    }

    private final Map<String, VaultRecord> records = new HashMap<>();
    private int seq = 0;

    public synchronized String tokenize(String cardNumber) {
        if (cardNumber == null) {
            throw new IllegalArgumentException("cardNumber must contain at least 4 digits");
        }
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < cardNumber.length(); i++) {
            char c = cardNumber.charAt(i);
            if (Character.isDigit(c)) {
                digits.append(c);
            }
        }
        if (digits.length() < 4) {
            throw new IllegalArgumentException("cardNumber must contain at least 4 digits");
        }
        String last4 = digits.substring(digits.length() - 4);
        seq++;
        String token = "tok_vault_" + seq;
        records.put(token, new VaultRecord(token, last4));
        return token;
    }

    public synchronized String getLast4(String token) {
        VaultRecord rec = records.get(token);
        return (rec != null && rec.active) ? rec.last4 : null;
    }

    public synchronized boolean revoke(String token) {
        VaultRecord rec = records.get(token);
        if (rec == null || !rec.active) {
            return false;
        }
        rec.active = false;
        return true;
    }

    public synchronized boolean isActive(String token) {
        VaultRecord rec = records.get(token);
        return rec != null && rec.active;
    }

    public synchronized String describe() {
        return "TokenVault:tokens=" + records.size();
    }
}

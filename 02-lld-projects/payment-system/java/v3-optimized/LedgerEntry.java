/**
 * Immutable double-entry ledger line item (v3-optimized).
 */
public class LedgerEntry {
    public final String entryId;
    public final String txId;
    public final String account;
    public final String direction;
    public final long amountCents;
    public final String currency;

    public LedgerEntry(String entryId, String txId, String account, String direction, long amountCents, String currency) {
        if (!"DEBIT".equals(direction) && !"CREDIT".equals(direction)) {
            throw new IllegalArgumentException("Invalid ledger direction: " + direction);
        }
        if (amountCents <= 0) {
            throw new IllegalArgumentException("amountCents must be positive");
        }
        this.entryId = entryId;
        this.txId = txId;
        this.account = account;
        this.direction = direction;
        this.amountCents = amountCents;
        this.currency = currency != null ? currency.toUpperCase() : "USD";
    }

    public String describe() {
        return "LedgerEntry:" + entryId + ":" + txId + ":" + account + ":" + direction + ":" + amountCents + currency;
    }
}

/**
 * Money value object for payment-system (v1-basic).
 */
public class Money {
    private final String id = "Money";
    private final long amountCents;
    private final String currency;

    public Money() {
        this(0L, "USD");
    }

    public Money(long amountCents, String currency) {
        if (amountCents < 0) {
            throw new IllegalArgumentException("amountCents must be non-negative");
        }
        if (currency == null || currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code");
        }
        this.amountCents = amountCents;
        this.currency = currency.toUpperCase();
    }

    public long getAmountCents() {
        return amountCents;
    }

    public String getCurrency() {
        return currency;
    }

    public Money add(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("Currency mismatch: " + currency + " vs " + other.currency);
        }
        return new Money(amountCents + other.amountCents, currency);
    }

    public String getId() {
        return id;
    }

    public String describe() {
        return "Money:" + id;
    }
}

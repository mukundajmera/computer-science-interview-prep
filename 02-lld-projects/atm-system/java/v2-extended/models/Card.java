import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Card.java - ATM/Debit card linked to one or more accounts.
 * 
 * DESIGN: Card is separate from Account for flexibility
 * - One card can be linked to multiple accounts
 * - Card can be blocked independently
 */
public class Card {
    private final String cardNumber;
    private final String holderName;
    private final List<Account> linkedAccounts;

    public Card(String cardNumber, String holderName) {
        this.cardNumber = cardNumber;
        this.holderName = holderName;
        this.linkedAccounts = new ArrayList<>();
    }

    public Card(String cardNumber, String holderName, Account linkedAccount) {
        this(cardNumber, holderName);
        if (linkedAccount != null) {
            this.linkedAccounts.add(linkedAccount);
        }
    }

    public void linkAccount(Account account) {
        if (account != null) {
            linkedAccounts.add(account);
        }
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public String getHolderName() {
        return holderName;
    }

    public List<Account> getLinkedAccounts() {
        return Collections.unmodifiableList(linkedAccounts);
    }

    public Account getPrimaryAccount() {
        return linkedAccounts.isEmpty() ? null : linkedAccounts.get(0);
    }

    public Account getLinkedAccount() {
        return getPrimaryAccount();
    }

    /**
     * Return masked card number for display.
     * SECURITY: Never show full card number.
     */
    public String getMaskedNumber() {
        return "XXXX-XXXX-XXXX-" + cardNumber.substring(cardNumber.length() - 4);
    }
}

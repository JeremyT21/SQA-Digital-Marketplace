// Represents a user account with username, type, and credit balance in cents.
public class UserAccount {
    private final String username;
    private long creditCents;
    private final String accountType;

    // Creates a user account.
    public UserAccount(String username, String accountType, long creditCents) {
        this.username = username;
        this.accountType = accountType;
        this.creditCents = creditCents;
    }

    // Returns the username.
    public String getUsername() {
        return username;
    }

    // Returns the account type.
    public String getAccountType() {
        return accountType;
    }

    // Returns the credit balance in cents.
    public long getCreditCents() {
        return creditCents;
    }

    // Updates the credit balance in cents.
    public void setCreditCents(long creditCents) {
        this.creditCents = creditCents;
    }
}

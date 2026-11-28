// Holds parsed fields and metadata for one merged transaction line.
public class TransactionRecord {
    public static final String DELETE = "02";
    public static final String CREATE = "01";
    public static final String END_SESSION = "00";
    public static final String SELL = "03";
    public static final String BUY = "04";
    public static final String REFUND = "05";
    public static final String ADD_CREDIT = "06";

    private final String code;
    private final String username;
    private final String accountType;
    private final String gameTitle;
    private final String sellerName;
    private final String buyerName;
    private final long amountCents;
    private final String originalLine;
    private final int lineNumber;

    // Constructs a transaction record with all parsed fields and line info.
    public TransactionRecord(String code, String username, String accountType, String gameTitle,
                             String sellerName, String buyerName, long amountCents,
                             String originalLine, int lineNumber) {
        this.code = code;
        this.username = username;
        this.accountType = accountType;
        this.gameTitle = gameTitle;
        this.sellerName = sellerName;
        this.buyerName = buyerName;
        this.amountCents = amountCents;
        this.originalLine = originalLine;
        this.lineNumber = lineNumber;
    }

    // Returns the 1-based line number in the transaction file.
    public int getLineNumber() {
        return lineNumber;
    }

    // Returns the raw transaction line text.
    public String getOriginalLine() {
        return originalLine;
    }

    // Returns the transaction amount in cents.
    public long getAmountCents() {
        return amountCents;
    }

    // Returns the buyer's username.
    public String getBuyerName() {
        return buyerName;
    }

    // Returns the seller's username.
    public String getSellerName() {
        return sellerName;
    }

    // Returns the game title.
    public String getGameTitle() {
        return gameTitle;
    }

    // Returns the account type code.
    public String getAccountType() {
        return accountType;
    }

    // Returns the target username.
    public String getUsername() {
        return username;
    }

    // Returns the two-digit transaction code.
    public String getCode() {
        return code;
    }
}

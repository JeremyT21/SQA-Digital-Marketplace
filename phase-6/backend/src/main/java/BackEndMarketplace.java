import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// Stores accounts, listings, and collections and executes transaction rules.
public class BackEndMarketplace {

    private List<GameListing> listings;
    private List<UserOwnsGame> collections;
    private List<UserAccount> accounts;

    // Initializes empty lists for listings, collections, and accounts.
    public BackEndMarketplace() {
        this.listings = new ArrayList<>();
        this.collections = new ArrayList<>();
        this.accounts = new ArrayList<>();
    }

    // Loads initial accounts, listings, and collections into memory.
    public void loadData(List<UserAccount> accounts, List<GameListing> listings,
                         List<UserOwnsGame> collections) {
        this.accounts = accounts;
        this.listings = listings;
        this.collections = collections;
    }

    // Returns current game ownership records.
    public List<UserOwnsGame> getCollections() {
        return collections;
    }

    // Returns current game listings.
    public List<GameListing> getListings() {
        return listings;
    }

    // Returns current user accounts.
    public List<UserAccount> getAccounts() {
        return accounts;
    }

    // Dispatches a transaction by code; returns "" on success or an error message.
    public String applyTransaction(TransactionRecord record) {
        String code = record.getCode();

        if (TransactionRecord.END_SESSION.equals(code))
        {
            return "";
        }

        if (TransactionRecord.CREATE.equals(code))
        {
            return createAccount(record);
        }

        if (TransactionRecord.DELETE.equals(code))
        {
            return deleteAccount(record);
        }

        if (TransactionRecord.SELL.equals(code))
        {
            return sellGame(record);
        }

        if (TransactionRecord.BUY.equals(code))
        {
            return buyGame(record);
        }

        if (TransactionRecord.REFUND.equals(code))
        {
            return refund(record);
        }

        if (TransactionRecord.ADD_CREDIT.equals(code))
        {
            return addCredit(record);
        }

        return "unknown transaction code " + code;
    }

    // Adds credit to an existing account.
    private String addCredit(TransactionRecord record) {
        UserAccount user = findAccount(record.getUsername());
        if (user == null) {
            return "account '" + record.getUsername() + "' does not exist";
        }
        long total = user.getCreditCents() + record.getAmountCents();

        user.setCreditCents(total);
        return "";
    }

    // Transfers credit from seller back to buyer if seller has enough funds.
    private String refund(TransactionRecord record) {
        UserAccount buyer = findAccount(record.getBuyerName());
        UserAccount seller = findAccount(record.getSellerName());
        if (buyer == null) {
            return "buyer '" + record.getBuyerName() + "' does not exist";
        }
        if (seller == null) {
            return "seller '" + record.getSellerName() + "' does not exist";
        }
        long amount = record.getAmountCents();
        if (seller.getCreditCents() < amount) {
            return "seller '" + seller.getUsername() + "' has insufficient credit for the refund";
        }

        seller.setCreditCents(seller.getCreditCents() - amount);
        buyer.setCreditCents(buyer.getCreditCents() + amount);
        return "";
    }

    // Processes a game purchase if buyer and listing are valid and affordable.
    private String buyGame(TransactionRecord record) {
        UserAccount buyer = findAccount(record.getBuyerName());
        UserAccount seller = findAccount(record.getSellerName());
        if (buyer == null) {
            return "buyer '" + record.getBuyerName() + "' does not exist";
        }
        if (buyer.getAccountType().equals("SS")) {
            return "account '" + buyer.getUsername() + "' is sell-only and cannot buy";
        }
        GameListing listing = findListing(record.getGameTitle(), record.getSellerName());
        if (listing == null) {
            return "no listing of '" + record.getGameTitle() + "' by '" + record.getSellerName() + "'";
        }
        long price = listing.getPriceCents();
        if (buyer.getCreditCents() < price) {
            return "buyer '" + buyer.getUsername() + "' has insufficient credit";
        }
        buyer.setCreditCents(buyer.getCreditCents() - price);
        seller.setCreditCents(seller.getCreditCents() + price);
        collections.add(new UserOwnsGame(listing.getGameTitle(), buyer.getUsername()));
        return "";
    }

    // Adds a new game listing if seller exists, can sell, and hasn't listed it.
    private String sellGame(TransactionRecord record) {
        UserAccount seller = findAccount(record.getSellerName());
        if (seller == null) {
            return "seller '" + record.getSellerName() + "' does not exist";
        }
        if (seller.getAccountType().equals("BS")) {
            return "account '" + seller.getUsername() + "' is buy-only and cannot sell";
        }
        if (findListing(record.getGameTitle(), record.getSellerName()) != null) {
            return "'" + seller.getUsername() + "' already lists '" + record.getGameTitle() + "'";
        }
        listings.add(new GameListing(record.getGameTitle(), seller.getUsername(), record.getAmountCents()));
        return "";
    }

    // Removes an account along with its listings and owned games.
    private String deleteAccount(TransactionRecord record) {
        UserAccount user = findAccount(record.getUsername());
        if (user == null) {
            return "account '" + record.getUsername() + "' does not exist";
        }
        accounts.remove(user);
        for (Iterator<GameListing> it = listings.iterator(); it.hasNext(); ) {
            if (it.next().getSellerName().equals(user.getUsername())) {
                it.remove();
            }
        }
        for (Iterator<UserOwnsGame> it = collections.iterator(); it.hasNext(); ) {
            if (it.next().getOwnerUsername().equals(user.getUsername())) {
                it.remove();
            }
        }
        return "";
    }

    // Creates a new user account if username and account type are valid.
    private String createAccount(TransactionRecord record) {
        String name = record.getUsername();
        if (name.isEmpty()) {
            return "username is empty";
        }
        if (!isValidType(record.getAccountType())) {
            return "invalid account type '" + record.getAccountType() + "'";
        }
        accounts.add(new UserAccount(name, record.getAccountType(), record.getAmountCents()));
        return "";
    }

    // Finds a listing matching game title and seller name, or null.
    private GameListing findListing(String gameTitle, String sellerName) {
        for (GameListing g : listings) {
            if (g.getGameTitle().equals(gameTitle) && g.getSellerName().equals(sellerName)) {
                return g;
            }
        }
        return null;
    }

    // Finds a user account by username, or null.
    private UserAccount findAccount(String username) {
        for (UserAccount a : accounts) {
            if (a.getUsername().equals(username)) {
                return a;
            }
        }
        return null;
    }

    // Checks whether a user owns a given game title.
    private boolean owns(String gameTitle, String username) {
        for (UserOwnsGame c : collections) {
            if (c.getGameTitle().equals(gameTitle) && c.getOwnerUsername().equals(username)) {
                return true;
            }
        }
        return false;
    }

    // Checks if an account type code is valid (AA, FS, BS, SS).
    private static boolean isValidType(String type) {
        return type.equals("AA") || type.equals("FS") || type.equals("BS") || type.equals("SS");
    }
}

// Represents a game listing with title, seller, and price in cents.
public class GameListing {
    private final String gameTitle;
    private final String sellerName;
    private final long priceCents;

    // Creates a game listing.
    public GameListing(String gameTitle, String sellerName, long priceCents) {
        this.gameTitle = gameTitle;
        this.sellerName = sellerName;
        this.priceCents = priceCents;
    }

    // Returns the game title.
    public String getGameTitle() {
        return gameTitle;
    }

    // Returns the seller's username.
    public String getSellerName() {
        return sellerName;
    }

    // Returns the listing price in cents.
    public long getPriceCents() {
        return priceCents;
    }
}

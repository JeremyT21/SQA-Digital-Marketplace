// Represents a game title owned by a user.
public class UserOwnsGame {
    private final String gameTitle;
    private final String ownerUsername;

    // Creates a game ownership record.
    public UserOwnsGame(String gameTitle, String ownerUsername) {
        this.gameTitle = gameTitle;
        this.ownerUsername = ownerUsername;
    }

    // Returns the owned game title.
    public String getGameTitle() {
        return gameTitle;
    }

    // Returns the owner's username.
    public String getOwnerUsername() {
        return ownerUsername;
    }
}

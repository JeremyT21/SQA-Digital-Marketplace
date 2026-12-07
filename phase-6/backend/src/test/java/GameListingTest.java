import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

//statement coverage tests for GameListing, test names follow GameListing_method_number
class GameListingTest
{
    private final GameListing listing = new GameListing("Zelda", "alice", 4999);

    //GameListing constructor
    @Test
    void GameListing_GameListing_01()
    {
        GameListing created = new GameListing("Halo", "bob", 1);
        assertEquals("Halo", created.getGameTitle());
        assertEquals("bob", created.getSellerName());
        assertEquals(1, created.getPriceCents());
    }

    //getGameTitle
    @Test
    void GameListing_getGameTitle_01()
    {
        assertEquals("Zelda", listing.getGameTitle());
    }

    //getSellerName
    @Test
    void GameListing_getSellerName_01()
    {
        assertEquals("alice", listing.getSellerName());
    }

    //getPriceCents
    @Test
    void GameListing_getPriceCents_01()
    {
        assertEquals(4999, listing.getPriceCents());
    }
}

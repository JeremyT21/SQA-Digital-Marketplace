import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

//statement coverage tests for UserOwnsGame, test names follow UserOwnsGame_method_number
class UserOwnsGameTest
{
    private final UserOwnsGame ownership = new UserOwnsGame("Halo", "erin");

    //UserOwnsGame constructor
    @Test
    void UserOwnsGame_UserOwnsGame_01()
    {
        UserOwnsGame created = new UserOwnsGame("Doom", "frank");
        assertEquals("Doom", created.getGameTitle());
        assertEquals("frank", created.getOwnerUsername());
    }

    //getGameTitle
    @Test
    void UserOwnsGame_getGameTitle_01()
    {
        assertEquals("Halo", ownership.getGameTitle());
    }

    //getOwnerUsername
    @Test
    void UserOwnsGame_getOwnerUsername_01()
    {
        assertEquals("erin", ownership.getOwnerUsername());
    }
}

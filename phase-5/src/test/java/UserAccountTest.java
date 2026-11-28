import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

//statement coverage tests for UserAccount, test names follow UserAccount_method_number
class UserAccountTest
{
    //UserAccount constructor
    @Test
    void UserAccount_UserAccount_01()
    {
        UserAccount account = new UserAccount("dave", "FS", 1000);
        assertEquals("dave", account.getUsername());
        assertEquals("FS", account.getAccountType());
        assertEquals(1000, account.getCreditCents());
    }

    //getUsername
    @Test
    void UserAccount_getUsername_01()
    {
        assertEquals("dave", new UserAccount("dave", "FS", 0).getUsername());
    }

    //getAccountType
    @Test
    void UserAccount_getAccountType_01()
    {
        assertEquals("AA", new UserAccount("dave", "AA", 0).getAccountType());
    }

    //getCreditCents
    @Test
    void UserAccount_getCreditCents_01()
    {
        assertEquals(750, new UserAccount("dave", "FS", 750).getCreditCents());
    }

    //setCreditCents
    @Test
    void UserAccount_setCreditCents_01()
    {
        UserAccount account = new UserAccount("dave", "FS", 100);
        account.setCreditCents(2500);
        assertEquals(2500, account.getCreditCents());
    }
}

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BackEndMarketplaceTest
{
    private BackEndMarketplace marketplace;
    private List<UserAccount> accounts;
    private List<GameListing> listings;
    private List<UserOwnsGame> collections;

    @BeforeEach
    void setUp()
    {
        marketplace = new BackEndMarketplace();
        assertTrue(marketplace.getAccounts().isEmpty());
        assertTrue(marketplace.getListings().isEmpty());
        assertTrue(marketplace.getCollections().isEmpty());
        accounts = new ArrayList<>();
        accounts.add(new UserAccount("buyer", "BS", 10000));
        accounts.add(new UserAccount("seller", "SS", 5000));
        listings = new ArrayList<>();
        listings.add(new GameListing("Portal 2", "seller", 2500));
        collections = new ArrayList<>();
        collections.add(new UserOwnsGame("Hades", "buyer"));
        marketplace.loadData(accounts, listings, collections);
        assertEquals(List.of("account buyer BS 10000", "account seller SS 5000",
                "listing Portal 2 seller 2500", "ownership Hades buyer"), state());
    }

    @Test
    void BackEndMarketplace_applyTransaction_02()
    {
        TransactionRecord record = record("99", "", "", "", "", "", 0);
        assertRejected(record, "unknown transaction code 99");
    }

    @Test
    void BackEndMarketplace_createAccount_01()
    {
        TransactionRecord record = record("01", "", "FS", "", "", "", 0);
        assertRejected(record, "username is empty");
    }

    @Test
    void BackEndMarketplace_isValidType_01()
    {
        assertCreated("AA");
    }

    @Test
    void BackEndMarketplace_isValidType_02()
    {
        assertCreated("FS");
    }

    @Test
    void BackEndMarketplace_isValidType_03()
    {
        assertCreated("BS");
    }

    @Test
    void BackEndMarketplace_isValidType_04()
    {
        assertCreated("SS");
    }

    @Test
    void BackEndMarketplace_isValidType_05()
    {
        TransactionRecord record = record("01", "newuser", "ZZ", "", "", "", 0);
        assertRejected(record, "invalid account type 'ZZ'");
    }

    @Test
    void BackEndMarketplace_isValidType_06()
    {
        List<String> before = state();
        TransactionRecord record = record("01", "newuser", null, "", "", "", 0);
        try
        {
            marketplace.applyTransaction(record);
            fail("expected a null pointer exception");
        }
        catch (NullPointerException exception)
        {
            assertEquals(before, state());
        }
    }

    @Test
    void BackEndMarketplace_deleteAccount_01()
    {
        TransactionRecord record = record("02", "missing", "", "", "", "", 0);
        assertRejected(record, "account 'missing' does not exist");
    }

    @Test
    void BackEndMarketplace_deleteAccount_02()
    {
        listings.clear();
        listings.add(new GameListing("A", "buyer", 100));
        listings.add(new GameListing("B", "buyer", 200));
        listings.add(new GameListing("C", "seller", 300));
        collections.clear();
        collections.add(new UserOwnsGame("A", "buyer"));
        collections.add(new UserOwnsGame("B", "buyer"));
        collections.add(new UserOwnsGame("C", "seller"));
        TransactionRecord record = record("02", "buyer", "", "", "", "", 0);
        assertEquals("", marketplace.applyTransaction(record));
        assertEquals(List.of("account seller SS 5000", "listing C seller 300", "ownership C seller"),
                state());
    }

    @Test
    void BackEndMarketplace_sellGame_01()
    {
        TransactionRecord record = record("03", "", "", "Hades", "missing", "", 1000);
        assertRejected(record, "seller 'missing' does not exist");
    }

    @Test
    void BackEndMarketplace_sellGame_02()
    {
        TransactionRecord record = record("03", "", "", "Hades", "buyer", "", 1000);
        assertRejected(record, "account 'buyer' is buy-only and cannot sell");
    }

    @Test
    void BackEndMarketplace_sellGame_03()
    {
        TransactionRecord record = record("03", "", "", "Portal 2", "seller", "", 2500);
        assertRejected(record, "'seller' already lists 'Portal 2'");
    }

    @Test
    void BackEndMarketplace_sellGame_04()
    {
        List<String> expected = state();
        expected.add(3, "listing Hades seller 1000");
        TransactionRecord record = record("03", "", "", "Hades", "seller", "", 1000);
        assertEquals("", marketplace.applyTransaction(record));
        assertEquals(expected, state());
    }

    @Test
    void BackEndMarketplace_buyGame_01()
    {
        TransactionRecord record = record("04", "", "", "Portal 2", "seller", "missing", 0);
        assertRejected(record, "buyer 'missing' does not exist");
    }

    @Test
    void BackEndMarketplace_buyGame_02()
    {
        TransactionRecord record = record("04", "", "", "Portal 2", "seller", "seller", 0);
        assertRejected(record, "account 'seller' is sell-only and cannot buy");
    }

    @Test
    void BackEndMarketplace_buyGame_03()
    {
        listings.clear();
        listings.add(new GameListing("Portal 2", "other", 2500));
        TransactionRecord record = record("04", "", "", "Portal 2", "seller", "buyer", 0);
        assertRejected(record, "no listing of 'Portal 2' by 'seller'");
    }

    @Test
    void BackEndMarketplace_buyGame_04()
    {
        accounts.get(0).setCreditCents(2499);
        TransactionRecord record = record("04", "", "", "Portal 2", "seller", "buyer", 0);
        assertRejected(record, "buyer 'buyer' has insufficient credit");
    }

    @Test
    void BackEndMarketplace_refund_01()
    {
        TransactionRecord record = record("05", "", "", "", "seller", "missing", 1000);
        assertRejected(record, "buyer 'missing' does not exist");
    }

    @Test
    void BackEndMarketplace_refund_02()
    {
        TransactionRecord record = record("05", "", "", "", "missing", "buyer", 1000);
        assertRejected(record, "seller 'missing' does not exist");
    }

    @Test
    void BackEndMarketplace_refund_03()
    {
        accounts.get(1).setCreditCents(999);
        TransactionRecord record = record("05", "", "", "", "seller", "buyer", 1000);
        assertRejected(record, "seller 'seller' has insufficient credit for the refund");
    }

    @Test
    void BackEndMarketplace_refund_04()
    {
        accounts.get(1).setCreditCents(1000);
        TransactionRecord record = record("05", "", "", "", "seller", "buyer", 1000);
        assertEquals("", marketplace.applyTransaction(record));
        assertEquals(List.of("account buyer BS 11000", "account seller SS 0",
                "listing Portal 2 seller 2500", "ownership Hades buyer"), state());
    }

    @Test
    void BackEndMarketplace_addCredit_01()
    {
        TransactionRecord record = record("06", "missing", "BS", "", "", "", 1000);
        assertRejected(record, "account 'missing' does not exist");
    }

    @Test
    void BackEndMarketplace_owns_01() throws Exception
    {
        collections.add(new UserOwnsGame("Portal 2", "seller"));
        List<String> before = state();
        Method owns = BackEndMarketplace.class.getDeclaredMethod("owns", String.class, String.class);
        owns.setAccessible(true);
        try
        {
            assertEquals(false, owns.invoke(marketplace, "Portal 2", "buyer"));
            assertEquals(true, owns.invoke(marketplace, "Portal 2", "seller"));
        }
        catch (InvocationTargetException exception)
        {
            throw new AssertionError("ownership lookup failed", exception.getCause());
        }
        assertEquals(before, state());
    }

    private TransactionRecord record(String code, String username, String type, String title,
                                     String seller, String buyer, long amount)
    {
        return new TransactionRecord(code, username, type, title, seller, buyer, amount, "test record", 1);
    }

    private void assertRejected(TransactionRecord record, String expectedError)
    {
        List<String> before = state();
        assertEquals(expectedError, marketplace.applyTransaction(record));
        assertEquals(before, state());
    }

    private void assertCreated(String type)
    {
        List<String> expected = state();
        expected.add(2, "account newuser " + type + " 0");
        TransactionRecord record = record("01", "newuser", type, "", "", "", 0);
        assertEquals("", marketplace.applyTransaction(record));
        assertEquals(expected, state());
    }

    //copy field values so rejected transactions cannot hide changes
    private List<String> state()
    {
        List<String> values = new ArrayList<>();
        for (UserAccount account : marketplace.getAccounts())
        {
            values.add("account " + account.getUsername() + " " + account.getAccountType()
                    + " " + account.getCreditCents());
        }
        for (GameListing listing : marketplace.getListings())
        {
            values.add("listing " + listing.getGameTitle() + " " + listing.getSellerName()
                    + " " + listing.getPriceCents());
        }
        for (UserOwnsGame collection : marketplace.getCollections())
        {
            values.add("ownership " + collection.getGameTitle() + " " + collection.getOwnerUsername());
        }
        return values;
    }
}

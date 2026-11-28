import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BackEndFileManagerTest
{
    @TempDir
    Path directory;

    private BackEndFileManager files;

    @BeforeEach
    void setUp()
    {
        files = new BackEndFileManager();
    }

    @Test
    void BackEndFileManager_readAccounts_01() throws Exception
    {
        String valid = Files.readString(Path.of("src/test/resources/accounts/valid.txt"));
        Path input = writeInput("\n   \n" + valid + "invalid text\n");
        List<UserAccount> accounts = files.readAccounts(input);
        assertEquals(2, accounts.size());
        assertEquals("buyer", accounts.get(0).getUsername());
        assertEquals("BS", accounts.get(0).getAccountType());
        assertEquals(10000, accounts.get(0).getCreditCents());
        assertEquals("seller", accounts.get(1).getUsername());
        assertEquals("SS", accounts.get(1).getAccountType());
        assertEquals(5000, accounts.get(1).getCreditCents());
    }

    @Test
    void BackEndFileManager_readAccounts_02() throws Exception
    {
        String line = String.format("%-15s BS 000abc.00", "buyer");
        Path input = writeInput("\n" + line + "\nEND\n");
        try
        {
            files.readAccounts(input);
            fail("expected a malformed account error");
        }
        catch (IOException exception)
        {
            assertTrue(exception.getMessage().contains("malformed account record at line 2"));
            assertTrue(exception.getMessage().contains("invalid amount"));
        }
    }

    @Test
    void BackEndFileManager_readListings_01() throws Exception
    {
        String content = String.format("\n%-26s %-15s 025.00\n%-26s %-15s 010.00\nEND\ninvalid\n",
                "Portal 2", "seller", "Hades", "seller");
        List<GameListing> listings = files.readListings(writeInput(content));
        assertEquals(2, listings.size());
        assertEquals("Portal 2", listings.get(0).getGameTitle());
        assertEquals("seller", listings.get(0).getSellerName());
        assertEquals(2500, listings.get(0).getPriceCents());
        assertEquals("Hades", listings.get(1).getGameTitle());
        assertEquals("seller", listings.get(1).getSellerName());
        assertEquals(1000, listings.get(1).getPriceCents());
    }

    @Test
    void BackEndFileManager_readListings_02() throws Exception
    {
        String line = String.format("%-26s %-15s 025.00", "Portal 2", "seller");
        Path input = writeInput(line.substring(0, 48) + "\nEND\n");
        try
        {
            files.readListings(input);
            fail("expected a malformed listing error");
        }
        catch (IOException exception)
        {
            assertTrue(exception.getMessage().contains("malformed listing record at line 1"));
            assertTrue(exception.getMessage().contains("record too short"));
        }
    }

    @Test
    void BackEndFileManager_readCollections_01() throws Exception
    {
        String content = String.format("\n%-26s %-15s\n%-26s %-15s\nEND\ninvalid\n",
                "Hades", "buyer", "Portal 2", "seller");
        List<UserOwnsGame> collections = files.readCollections(writeInput(content));
        assertEquals(2, collections.size());
        assertEquals("Hades", collections.get(0).getGameTitle());
        assertEquals("buyer", collections.get(0).getOwnerUsername());
        assertEquals("Portal 2", collections.get(1).getGameTitle());
        assertEquals("seller", collections.get(1).getOwnerUsername());
    }

    @Test
    void BackEndFileManager_readCollections_02() throws Exception
    {
        String line = String.format("%-26s %-15s", "Hades", "buyer");
        Path input = writeInput(line.substring(0, 41) + "\nEND\n");
        try
        {
            files.readCollections(input);
            fail("expected a malformed collection error");
        }
        catch (IOException exception)
        {
            assertTrue(exception.getMessage().contains("malformed collection record at line 1"));
            assertTrue(exception.getMessage().contains("record too short"));
        }
    }

    @Test
    void BackEndFileManager_parseTransaction_01()
    {
        String line = "00";
        TransactionRecord record = files.parseTransaction(line, 7);
        assertRecord(record, line, "00", "", "", "", "", "", 0);
    }

    @Test
    void BackEndFileManager_parseTransaction_02()
    {
        String line = String.format("01 %-15s FS 000012.34", "newuser");
        TransactionRecord record = files.parseTransaction(line, 7);
        assertRecord(record, line, "01", "newuser", "FS", "", "", "", 1234);
    }

    @Test
    void BackEndFileManager_parseTransaction_03()
    {
        String line = String.format("02 %-15s BS 000000.00", "buyer");
        TransactionRecord record = files.parseTransaction(line, 7);
        assertRecord(record, line, "02", "buyer", "BS", "", "", "", 0);
    }

    @Test
    void BackEndFileManager_parseTransaction_05()
    {
        String line = String.format("03 %-26s %-15s 025.00", "Portal 2", "seller");
        TransactionRecord record = files.parseTransaction(line, 7);
        assertRecord(record, line, "03", "", "", "Portal 2", "seller", "", 2500);
    }

    @Test
    void BackEndFileManager_parseTransaction_06()
    {
        String line = String.format("04 %-26s %-15s %-15s", "Portal 2", "seller", "buyer");
        TransactionRecord record = files.parseTransaction(line, 7);
        assertRecord(record, line, "04", "", "", "Portal 2", "seller", "buyer", 0);
    }

    @Test
    void BackEndFileManager_parseTransaction_07()
    {
        String line = String.format("04 %-26s %-15s %-15s 025.00", "Portal 2", "seller", "buyer");
        TransactionRecord record = files.parseTransaction(line, 7);
        assertRecord(record, line, "04", "", "", "Portal 2", "seller", "buyer", 2500);
    }

    @Test
    void BackEndFileManager_parseTransaction_08()
    {
        String line = String.format("05 %-15s %-15s 000010.00", "buyer", "seller");
        TransactionRecord record = files.parseTransaction(line, 7);
        assertRecord(record, line, "05", "", "", "", "seller", "buyer", 1000);
    }

    @Test
    void BackEndFileManager_parseTransaction_09()
    {
        try
        {
            files.parseTransaction("0", 7);
            fail("expected a short transaction error");
        }
        catch (IllegalArgumentException exception)
        {
            assertEquals("transaction line too short", exception.getMessage());
        }
    }

    @Test
    void BackEndFileManager_parseTransaction_10()
    {
        try
        {
            files.parseTransaction("99", 7);
            fail("expected an unknown transaction error");
        }
        catch (IllegalArgumentException exception)
        {
            assertEquals("unknown transaction code '99'", exception.getMessage());
        }
    }

    @Test
    void BackEndFileManager_parseTransaction_11()
    {
        String line = String.format("06 %-15s BS 000001.ab", "buyer");
        try
        {
            files.parseTransaction(line, 7);
            fail("expected an invalid amount error");
        }
        catch (NumberFormatException exception)
        {
            assertTrue(exception.getMessage().contains("invalid amount"));
        }
    }

    @Test
    void BackEndFileManager_writeAccounts_01() throws Exception
    {
        List<UserAccount> accounts = new ArrayList<>();
        accounts.add(new UserAccount("buyer", "BS", 0));
        accounts.add(new UserAccount("seller", "SS", 99999999));
        Path output = directory.resolve("accounts.txt");
        files.writeAccounts(output, accounts);
        String expected = "buyer           BS 000000.00\nseller          SS 999999.99\nEND\n";
        assertEquals(expected, Files.readString(output));
    }

    @Test
    void BackEndFileManager_writeListings_01() throws Exception
    {
        List<GameListing> listings = new ArrayList<>();
        listings.add(new GameListing("Portal 2", "seller", 2500));
        listings.add(new GameListing("ABCDEFGHIJKLMNOPQRSTUVWXYZ", "seller", 99999));
        Path output = directory.resolve("listings.txt");
        files.writeListings(output, listings);
        String expected = "Portal 2                   seller          025.00\n"
                + "ABCDEFGHIJKLMNOPQRSTUVWXYZ seller          999.99\nEND\n";
        assertEquals(expected, Files.readString(output));
    }

    @Test
    void BackEndFileManager_writeCollections_01() throws Exception
    {
        List<UserOwnsGame> collections = new ArrayList<>();
        collections.add(new UserOwnsGame("Hades", "buyer"));
        collections.add(new UserOwnsGame("Portal 2", "seller"));
        Path output = directory.resolve("collections.txt");
        files.writeCollections(output, collections);
        String expected = "Hades                      buyer          \n"
                + "Portal 2                   seller         \nEND\n";
        assertEquals(expected, Files.readString(output));
    }

    @Test
    void BackEndFileManager_parseMoney_01()
    {
        String line = String.format("06 %-15s BS 000001234", "buyer");
        try
        {
            files.parseTransaction(line, 7);
            fail("expected a missing decimal point error");
        }
        catch (NumberFormatException exception)
        {
            assertTrue(exception.getMessage().contains("must have the form dollars.cents"));
        }
    }

    @Test
    void BackEndFileManager_parseMoney_02()
    {
        String line = String.format("06 %-15s BS .50      ", "buyer");
        TransactionRecord record = files.parseTransaction(line, 7);
        assertRecord(record, line, "06", "buyer", "BS", "", "", "", 50);
    }

    @Test
    void BackEndFileManager_formatMoney_01() throws Exception
    {
        List<UserAccount> accounts = new ArrayList<>();
        accounts.add(new UserAccount("buyer", "BS", -1));
        try
        {
            files.writeAccounts(directory.resolve("accounts.txt"), accounts);
            fail("expected a negative amount error");
        }
        catch (IllegalArgumentException exception)
        {
            assertEquals("negative amount -1", exception.getMessage());
        }
    }

    @Test
    void BackEndFileManager_formatMoney_02() throws Exception
    {
        List<UserAccount> accounts = new ArrayList<>();
        accounts.add(new UserAccount("buyer", "BS", 100000000));
        try
        {
            files.writeAccounts(directory.resolve("accounts.txt"), accounts);
            fail("expected an amount width error");
        }
        catch (IllegalArgumentException exception)
        {
            assertEquals("amount 1000000.00 does not fit in 9 characters", exception.getMessage());
        }
    }

    @Test
    void BackEndFileManager_padRight_01() throws Exception
    {
        List<UserOwnsGame> collections = new ArrayList<>();
        collections.add(new UserOwnsGame("ABCDEFGHIJKLMNOPQRSTUVWXYZX", "buyer"));
        Path output = directory.resolve("collections.txt");
        files.writeCollections(output, collections);
        assertEquals("ABCDEFGHIJKLMNOPQRSTUVWXYZ buyer          \nEND\n", Files.readString(output));
    }

    @Test
    void BackEndFileManager_extractField_01()
    {
        String line = String.format("04 %-26s %-15s %-15s 1.00", "Portal 2", "seller", "buyer");
        TransactionRecord record = files.parseTransaction(line, 7);
        assertRecord(record, line, "04", "", "", "Portal 2", "seller", "buyer", 100);
    }

    private Path writeInput(String content) throws IOException
    {
        Path input = directory.resolve("input.txt");
        Files.writeString(input, content);
        return input;
    }

    //check every parsed field including the source line
    private void assertRecord(TransactionRecord record, String originalLine, String code,
                              String username, String type, String title, String seller,
                              String buyer, long amount)
    {
        assertEquals(code, record.getCode());
        assertEquals(username, record.getUsername());
        assertEquals(type, record.getAccountType());
        assertEquals(title, record.getGameTitle());
        assertEquals(seller, record.getSellerName());
        assertEquals(buyer, record.getBuyerName());
        assertEquals(amount, record.getAmountCents());
        assertEquals(originalLine, record.getOriginalLine());
        assertEquals(7, record.getLineNumber());
    }
}

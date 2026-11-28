import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BackEndTest
{
    @TempDir
    Path directory;

    private Path accounts;
    private Path listings;
    private Path collections;
    private Path transactions;
    private String originalAccounts;
    private String originalListings;
    private String originalCollections;
    private PrintStream originalError;
    private PrintStream capturedError;
    private ByteArrayOutputStream errorBytes;

    @BeforeEach
    void setUp() throws Exception
    {
        accounts = directory.resolve("accounts.txt");
        listings = directory.resolve("listings.txt");
        collections = directory.resolve("collections.txt");
        transactions = directory.resolve("transactions.txt");
        Files.copy(Path.of("src/test/resources/accounts/valid.txt"), accounts);
        Files.copy(Path.of("src/test/resources/listings/valid.txt"), listings);
        Files.copy(Path.of("src/test/resources/collections/valid.txt"), collections);
        Files.copy(Path.of("src/test/resources/transactions/addcredit.txt"), transactions);
        originalAccounts = Files.readString(accounts);
        originalListings = Files.readString(listings);
        originalCollections = Files.readString(collections);
        originalError = System.err;
        errorBytes = new ByteArrayOutputStream();
        capturedError = new PrintStream(errorBytes, true, StandardCharsets.UTF_8);
        System.setErr(capturedError);
    }

    @AfterEach
    void tearDown()
    {
        System.setErr(originalError);
        capturedError.close();
    }

    @Test
    void BackEnd_executeBackEnd_01() throws Exception
    {
        String buy = String.format("04 %-26s %-15s %-15s", "Portal 2", "seller", "buyer");
        Files.writeString(transactions, Files.readString(transactions) + buy + "\n");
        BackEnd backend = new BackEnd();
        assertEquals(0, backend.executeBackEnd(arguments()));
        assertEquals("", errors());
        String expectedAccounts = String.format("%-15s BS 000085.00\n%-15s SS 000075.00\nEND\n",
                "buyer", "seller");
        String expectedCollections = String.format("%-26s %-15s\n%-26s %-15s\nEND\n",
                "Hades", "buyer", "Portal 2", "buyer");
        assertEquals(expectedAccounts, Files.readString(accounts));
        assertEquals(originalListings, Files.readString(listings));
        assertEquals(expectedCollections, Files.readString(collections));
    }

    @Test
    void BackEnd_executeBackEnd_02() throws Exception
    {
        String[] paths = arguments();
        Path missing = directory.resolve("missing-accounts.txt");
        paths[0] = missing.toString();
        BackEnd backend = new BackEnd();
        assertEquals(1, backend.executeBackEnd(paths));
        assertFatalPath(missing);
        assertOriginalFiles();
    }

    @Test
    void BackEnd_executeBackEnd_03() throws Exception
    {
        String[] paths = arguments();
        Path missing = directory.resolve("missing-listings.txt");
        paths[1] = missing.toString();
        BackEnd backend = new BackEnd();
        assertEquals(1, backend.executeBackEnd(paths));
        assertFatalPath(missing);
        assertOriginalFiles();
    }

    @Test
    void BackEnd_executeBackEnd_04() throws Exception
    {
        String[] paths = arguments();
        Path missing = directory.resolve("missing-collections.txt");
        paths[2] = missing.toString();
        BackEnd backend = new BackEnd();
        assertEquals(1, backend.executeBackEnd(paths));
        assertFatalPath(missing);
        assertOriginalFiles();
    }

    @Test
    void BackEnd_executeBackEnd_05() throws Exception
    {
        FailingFileManager files = new FailingFileManager("accounts");
        BackEnd backend = injectedBackend(files);
        assertEquals(1, backend.executeBackEnd(arguments()));
        assertEquals(List.of("readAccounts", "readListings", "readCollections", "openTransactions",
                "writeAccounts"), files.calls);
        assertFatalPath(accounts);
        assertTrue(errors().contains("file write error"), errors());
        assertTrue(errors().contains("accounts write failed"), errors());
        assertOriginalFiles();
    }

    @Test
    void BackEnd_executeBackEnd_06() throws Exception
    {
        FailingFileManager files = new FailingFileManager("listings");
        BackEnd backend = injectedBackend(files);
        assertEquals(1, backend.executeBackEnd(arguments()));
        assertEquals(List.of("readAccounts", "readListings", "readCollections", "openTransactions",
                "writeAccounts", "writeListings"), files.calls);
        assertFatalPath(listings);
        assertTrue(errors().contains("file write error"), errors());
        assertTrue(errors().contains("listings write failed"), errors());
        assertEquals(Files.readString(Path.of("src/test/resources/expected/accounts-after-addcredit.txt")),
                Files.readString(accounts));
        assertEquals(originalListings, Files.readString(listings));
        assertEquals(originalCollections, Files.readString(collections));
    }

    @Test
    void BackEnd_executeBackEnd_07() throws Exception
    {
        FailingFileManager files = new FailingFileManager("collections");
        BackEnd backend = injectedBackend(files);
        assertEquals(1, backend.executeBackEnd(arguments()));
        assertEquals(List.of("readAccounts", "readListings", "readCollections", "openTransactions",
                "writeAccounts", "writeListings", "writeCollections"), files.calls);
        assertFatalPath(collections);
        assertTrue(errors().contains("file write error"), errors());
        assertTrue(errors().contains("collections write failed"), errors());
        assertEquals(Files.readString(Path.of("src/test/resources/expected/accounts-after-addcredit.txt")),
                Files.readString(accounts));
        assertEquals(originalListings, Files.readString(listings));
        assertEquals(originalCollections, Files.readString(collections));
    }

    @Test
    void BackEnd_processMergedTransactions_01() throws Exception
    {
        Files.writeString(transactions, "\n   \n99\n");
        BackEnd backend = new BackEnd();
        assertEquals(1, backend.executeBackEnd(arguments()));
        assertFatalPath(transactions);
        assertTrue(errors().contains("line 3"), errors());
        assertTrue(errors().contains("unknown transaction code 99"), errors());
        assertOriginalFiles();
    }

    @Test
    void BackEnd_processMergedTransactions_02() throws Exception
    {
        String[] paths = arguments();
        Path missing = directory.resolve("missing-transactions.txt");
        paths[3] = missing.toString();
        BackEnd backend = new BackEnd();
        assertEquals(1, backend.executeBackEnd(paths));
        assertFatalPath(missing);
        assertOriginalFiles();
    }

    @Test
    void BackEnd_processMergedTransactions_03() throws Exception
    {
        String rejected = String.format("06 %-15s BS 000010.00", "missing");
        Files.writeString(transactions, rejected + "\n" + Files.readString(transactions));
        BackEnd backend = new BackEnd();
        assertEquals(0, backend.executeBackEnd(arguments()));
        assertTrue(errors().contains("error failed constraint"), errors());
        assertTrue(errors().contains("line 1 record 06 missing bs 000010 00"), errors());
        assertFalse(errors().contains("error fatal"), errors());
        assertEquals(Files.readString(Path.of("src/test/resources/expected/accounts-after-addcredit.txt")),
                Files.readString(accounts));
        assertEquals(originalListings, Files.readString(listings));
        assertEquals(originalCollections, Files.readString(collections));
    }

    @Test
    void BackEnd_processMergedTransactions_04() throws Exception
    {
        FailingFileManager files = new FailingFileManager("reader");
        BackEnd backend = injectedBackend(files);
        assertEquals(1, backend.executeBackEnd(arguments()));
        assertEquals(List.of("readAccounts", "readListings", "readCollections", "openTransactions"),
                files.calls);
        assertFatalPath(transactions);
        assertTrue(errors().contains("transaction read failed"), errors());
        assertTrue(files.reader.closed);
        assertOriginalFiles();
    }

    private BackEnd injectedBackend(FailingFileManager files)
    {
        return new BackEnd(files, new BackEndMarketplace(), new ErrorLogger(capturedError));
    }

    private String[] arguments()
    {
        String[] paths = new String[4];
        paths[0] = accounts.toString();
        paths[1] = listings.toString();
        paths[2] = collections.toString();
        paths[3] = transactions.toString();
        return paths;
    }

    private String errors()
    {
        return errorBytes.toString(StandardCharsets.UTF_8);
    }

    private void assertFatalPath(Path path)
    {
        assertTrue(errors().contains("error fatal"), errors());
        assertTrue(errors().contains(path.getFileName().toString().replace('-', ' ').replace('.', ' ')), errors());
    }

    private void assertOriginalFiles() throws Exception
    {
        assertEquals(originalAccounts, Files.readString(accounts));
        assertEquals(originalListings, Files.readString(listings));
        assertEquals(originalCollections, Files.readString(collections));
    }

    //record the pipeline calls and fail at the requested operation
    private static class FailingFileManager extends BackEndFileManager
    {
        private final String failure;
        private final List<String> calls = new ArrayList<>();
        private FailingReader reader;

        FailingFileManager(String failure)
        {
            this.failure = failure;
        }

        @Override
        public List<UserAccount> readAccounts(Path path) throws IOException
        {
            calls.add("readAccounts");
            return super.readAccounts(path);
        }

        @Override
        public List<GameListing> readListings(Path path) throws IOException
        {
            calls.add("readListings");
            return super.readListings(path);
        }

        @Override
        public List<UserOwnsGame> readCollections(Path path) throws IOException
        {
            calls.add("readCollections");
            return super.readCollections(path);
        }

        @Override
        public BufferedReader openMergedTransactions(Path path) throws IOException
        {
            calls.add("openTransactions");
            if (failure.equals("reader"))
            {
                reader = new FailingReader();
                return reader;
            }
            return super.openMergedTransactions(path);
        }

        @Override
        public void writeAccounts(Path path, List<UserAccount> accounts) throws IOException
        {
            calls.add("writeAccounts");
            if (failure.equals("accounts"))
            {
                throw new IOException("accounts write failed");
            }
            super.writeAccounts(path, accounts);
        }

        @Override
        public void writeListings(Path path, List<GameListing> listings) throws IOException
        {
            calls.add("writeListings");
            if (failure.equals("listings"))
            {
                throw new IllegalArgumentException("listings write failed");
            }
            super.writeListings(path, listings);
        }

        @Override
        public void writeCollections(Path path, List<UserOwnsGame> collections) throws IOException
        {
            calls.add("writeCollections");
            if (failure.equals("collections"))
            {
                throw new IOException("collections write failed");
            }
            super.writeCollections(path, collections);
        }
    }

    //return one record before simulating a read failure
    private static class FailingReader extends BufferedReader
    {
        private boolean firstRead = true;
        private boolean closed;

        FailingReader()
        {
            super(new StringReader(""));
        }

        @Override
        public String readLine() throws IOException
        {
            if (firstRead)
            {
                firstRead = false;
                return "00";
            }
            throw new IOException("transaction read failed");
        }

        @Override
        public void close() throws IOException
        {
            closed = true;
            super.close();
        }
    }
}

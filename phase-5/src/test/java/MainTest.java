import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class MainTest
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
    private String errorText;
    private String outputText;

    //copy clean fixtures so each process has its own files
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
    }

    @Test
    void Main_main_01() throws Exception
    {
        int status = runMain(arguments());
        assertEquals(0, status);
        assertEquals("", errorText);
        assertEquals("", outputText);
        assertEquals(Files.readString(Path.of("src/test/resources/expected/accounts-after-addcredit.txt")),
                Files.readString(accounts));
        assertEquals(Files.readString(Path.of("src/test/resources/expected/listings-after-addcredit.txt")),
                Files.readString(listings));
        assertEquals(Files.readString(Path.of("src/test/resources/expected/collections-after-addcredit.txt")),
                Files.readString(collections));
    }

    @Test
    void Main_main_02() throws Exception
    {
        Files.writeString(transactions, "\n   \n99\n");
        int status = runMain(arguments());
        assertEquals(1, status);
        assertTrue(errorText.contains("error fatal"), errorText);
        assertTrue(errorText.contains("line 3"), errorText);
        assertTrue(errorText.contains("transactions txt"), errorText);
        assertOriginalFiles();
    }

    @Test
    void Main_main_03() throws Exception
    {
        String[] paths = arguments();
        Path missing = directory.resolve("missing-accounts.txt");
        paths[0] = missing.toString();
        int status = runMain(paths);
        assertFileFailure(status, missing);
    }

    @Test
    void Main_main_04() throws Exception
    {
        String[] paths = arguments();
        Path missing = directory.resolve("missing-listings.txt");
        paths[1] = missing.toString();
        int status = runMain(paths);
        assertFileFailure(status, missing);
    }

    @Test
    void Main_main_05() throws Exception
    {
        String[] paths = arguments();
        Path missing = directory.resolve("missing-collections.txt");
        paths[2] = missing.toString();
        int status = runMain(paths);
        assertFileFailure(status, missing);
    }

    @Test
    void Main_main_06() throws Exception
    {
        String[] paths = arguments();
        Path missing = directory.resolve("missing-transactions.txt");
        paths[3] = missing.toString();
        int status = runMain(paths);
        assertFileFailure(status, missing);
    }

    @Test
    void Main_main_07() throws Exception
    {
        String rejected = String.format("06 %-15s BS 000010.00", "missing");
        String accepted = Files.readString(transactions);
        Files.writeString(transactions, rejected + "\n" + accepted);
        int status = runMain(arguments());
        assertEquals(0, status);
        assertTrue(errorText.contains("error failed constraint"), errorText);
        assertTrue(errorText.contains("line 1 record 06 missing bs 000010 00"), errorText);
        assertFalse(errorText.contains("error fatal"), errorText);
        assertEquals(Files.readString(Path.of("src/test/resources/expected/accounts-after-addcredit.txt")),
                Files.readString(accounts));
        assertEquals(originalListings, Files.readString(listings));
        assertEquals(originalCollections, Files.readString(collections));
    }

    @Test
    void Main_main_08() throws Exception
    {
        Files.writeString(accounts, originalAccounts.replace("000100.00", "000015.00"));
        String buy = String.format("04 %-26s %-15s %-15s", "Portal 2", "seller", "buyer");
        Files.writeString(transactions, Files.readString(transactions) + buy + "\n");
        int status = runMain(arguments());
        assertEquals(0, status);
        assertEquals("", errorText);
        String expectedAccounts = String.format("%-15s BS 000000.00\n%-15s SS 000075.00\nEND\n",
                "buyer", "seller");
        String expectedCollections = String.format("%-26s %-15s\n%-26s %-15s\nEND\n",
                "Hades", "buyer", "Portal 2", "buyer");
        assertEquals(expectedAccounts, Files.readString(accounts));
        assertEquals(originalListings, Files.readString(listings));
        assertEquals(expectedCollections, Files.readString(collections));
    }

    @Test
    void Main_main_09() throws Exception
    {
        int status = runMain(new String[0]);
        assertUsageFailure(status);
    }

    @Test
    void Main_main_10() throws Exception
    {
        String[] paths = new String[3];
        paths[0] = accounts.toString();
        paths[1] = listings.toString();
        paths[2] = collections.toString();
        int status = runMain(paths);
        assertUsageFailure(status);
    }

    //run the entry point without exiting the junit process
    private int runMain(String[] arguments) throws Exception
    {
        String javaName = "java";
        if (System.getProperty("os.name").startsWith("Windows"))
        {
            javaName = "java.exe";
        }
        Path javaPath = Path.of(System.getProperty("java.home"), "bin", javaName);
        String classes = System.getProperty("backend.classes", "out/main");
        List<String> command = new ArrayList<>();
        command.add(javaPath.toString());
        command.add("-cp");
        command.add(Path.of(classes).toAbsolutePath().toString());
        command.add("Main");
        for (String argument : arguments)
        {
            command.add(argument);
        }
        Path errorFile = directory.resolve("stderr.txt");
        Path outputFile = directory.resolve("stdout.txt");
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.redirectError(errorFile.toFile());
        builder.redirectOutput(outputFile.toFile());
        Process process = builder.start();
        boolean finished = process.waitFor(15, TimeUnit.SECONDS);
        if (!finished)
        {
            process.destroyForcibly();
            process.waitFor(5, TimeUnit.SECONDS);
            fail("the backend process did not finish within fifteen seconds");
        }
        errorText = Files.readString(errorFile);
        outputText = Files.readString(outputFile);
        assertTrue(errorText.matches("[a-z0-9 \\r\\n]*"), errorText);
        return process.exitValue();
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

    private void assertOriginalFiles() throws Exception
    {
        assertEquals(originalAccounts, Files.readString(accounts));
        assertEquals(originalListings, Files.readString(listings));
        assertEquals(originalCollections, Files.readString(collections));
    }

    private void assertFileFailure(int status, Path missing) throws Exception
    {
        assertEquals(1, status);
        assertTrue(errorText.contains("error fatal"), errorText);
        assertTrue(errorText.contains(missing.getFileName().toString().replace('-', ' ').replace('.', ' ')), errorText);
        assertOriginalFiles();
    }

    private void assertUsageFailure(int status) throws Exception
    {
        assertEquals(1, status);
        assertTrue(errorText.contains("usage java main accounts listings collections transactions"),
                errorText);
        assertFalse(errorText.contains("exception"), errorText);
        assertOriginalFiles();
    }
}

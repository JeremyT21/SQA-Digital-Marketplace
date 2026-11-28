import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

// Runs the full batch pipeline: read files, apply transactions, and save results.
public class BackEnd {
    private final BackEndFileManager files;
    private final BackEndMarketplace marketplace;
    private final ErrorLogger errors;

    // Initializes file manager, marketplace state, and error logger.
    public BackEnd() {
        this.files = new BackEndFileManager();
        this.marketplace = new BackEndMarketplace();
        this.errors = new ErrorLogger(System.err);
    }

    //use supplied dependencies for controlled file failures
    BackEnd(BackEndFileManager files, BackEndMarketplace marketplace, ErrorLogger errors)
    {
        this.files = files;
        this.marketplace = marketplace;
        this.errors = errors;
    }

    // Loads data files, processes transactions, and writes updated files back.
    public int executeBackEnd(String[] args) {
        //check the argument count before reading any paths
        if (args.length != 4)
        {
            errors.logFatal("arguments", "usage java main accounts listings collections transactions", null);
            return 1;
        }

        Path accountsPath = Paths.get(args[0]);
        Path listingsPath = Paths.get(args[1]);
        Path collectionsPath = Paths.get(args[2]);
        String transactionsPath = args[3];

        List<UserAccount> accounts;
        List<GameListing> listings;
        List<UserOwnsGame> collections;
        try {
            accounts = files.readAccounts(accountsPath);
        } catch (IOException e) {
            errors.logFatal("bad file:", e.getMessage(), accountsPath);
            return 1;
        }
        try {
            listings = files.readListings(listingsPath);
        } catch (IOException e) {
            errors.logFatal("bad file:", e.getMessage(), listingsPath);
            return 1;
        }
        try {
            collections = files.readCollections(collectionsPath);
        } catch (IOException e) {
            errors.logFatal("bad file:", e.getMessage(), collectionsPath);
            return 1;
        }

        marketplace.loadData(accounts, listings, collections);

        if (!processMergedTransactions(transactionsPath)) {
            return 1;
        }

        try {
            files.writeAccounts(accountsPath, marketplace.getAccounts());
        } catch (IOException | IllegalArgumentException e) {
            errors.logFatal("file write error", e.getMessage(), accountsPath);
            return 1;
        }
        try {
            files.writeListings(listingsPath, marketplace.getListings());
        } catch (IOException | IllegalArgumentException e) {
            errors.logFatal("file write error", e.getMessage(), listingsPath);
            return 1;
        }
        try {
            files.writeCollections(collectionsPath, marketplace.getCollections());
        } catch (IOException | IllegalArgumentException e) {
            errors.logFatal("file write error", e.getMessage(), collectionsPath);
            return 1;
        }
        return 0;
    }

    // Reads and applies each merged transaction line; returns false on fatal error.
    private boolean processMergedTransactions(String path) {
        Path transactionsPath = Paths.get(path);
        try (BufferedReader reader = files.openMergedTransactions(transactionsPath)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                TransactionRecord record;
                try {
                    record = files.parseTransaction(line, lineNumber);
                } catch (IllegalArgumentException e) {
                    errors.logFatal("bad line:",
                            "line " + lineNumber + ": " + e.getMessage(), transactionsPath);
                    return false;
                }
                String problem = marketplace.applyTransaction(record);
                if (!problem.isEmpty()) {
                    errors.logConstraint(problem, record);
                }
            }
        } catch (IOException e) {
            errors.logFatal("bad file:", e.getMessage(), transactionsPath);
            return false;
        }
        return true;
    }
}

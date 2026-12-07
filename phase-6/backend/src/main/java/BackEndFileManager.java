import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// Reads, parses, formats, and writes fixed-width data and transaction files.
public class BackEndFileManager {
    private final int USERNAME_SIZE = 15;
    private final int ACCOUNT_TYPE_SIZE = 2;
    private final int CREDIT_SIZE = 9;
    private final String END_MARK = "END";
    private final int GAME_TITLE_LIMIT = 26;
    private final int PRICE_SIZE = 6;

    // Reads user accounts from a file until EOF or END.
    public List<UserAccount> readAccounts(Path path) throws IOException {
        List<UserAccount> accounts = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (extractField(line, 0, USERNAME_SIZE).trim().equals(END_MARK))
                {
                    break;
                }
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    int needed = USERNAME_SIZE + 1 + ACCOUNT_TYPE_SIZE + 1 + CREDIT_SIZE;
                    requireLength(line, needed);
                    int at = 0;
                    String username = extractField(line, at, USERNAME_SIZE).trim();
                    at += USERNAME_SIZE + 1;
                    String type = extractField(line, at, ACCOUNT_TYPE_SIZE).trim();
                    at += ACCOUNT_TYPE_SIZE + 1;
                    long credit = parseMoney(extractField(line, at, CREDIT_SIZE));
                    accounts.add(new UserAccount(username, type, credit));
                } catch (IllegalArgumentException e) {
                    throw new IOException("malformed account record at line " + lineNumber + ": " + e.getMessage());
                }
            }
        }
        return accounts;
    }

    // Reads game listings from a file until EOF or END.
    public List<GameListing> readListings(Path path) throws IOException {
        List<GameListing> listings = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (extractField(line, 0, GAME_TITLE_LIMIT).trim().equals(END_MARK))
                {
                    break;
                }
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    requireLength(line, GAME_TITLE_LIMIT + 1 + USERNAME_SIZE + 1 + PRICE_SIZE);
                    int at = 0;
                    String title = extractField(line, at, GAME_TITLE_LIMIT).trim();
                    at += GAME_TITLE_LIMIT + 1;
                    String seller = extractField(line, at, USERNAME_SIZE).trim();
                    at += USERNAME_SIZE + 1;
                    long price = parseMoney(extractField(line, at, PRICE_SIZE));
                    listings.add(new GameListing(title, seller, price));
                } catch (IllegalArgumentException e) {
                    throw new IOException("malformed listing record at line " + lineNumber + ": " + e.getMessage());
                }
            }
        }
        return listings;
    }

    // Reads game ownership records from a file until EOF or END.
    public List<UserOwnsGame> readCollections(Path path) throws IOException {
        List<UserOwnsGame> collections = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (extractField(line, 0, GAME_TITLE_LIMIT).trim().equals(END_MARK))
                {
                    break;
                }
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    requireLength(line, GAME_TITLE_LIMIT + 1 + USERNAME_SIZE);
                    int at = 0;
                    String title = extractField(line, at, GAME_TITLE_LIMIT).trim();
                    at += GAME_TITLE_LIMIT + 1;
                    String owner = extractField(line, at, USERNAME_SIZE).trim();
                    collections.add(new UserOwnsGame(title, owner));
                } catch (IllegalArgumentException e) {
                    throw new IOException("malformed collection record at line " + lineNumber + ": " + e.getMessage());
                }
            }
        }
        return collections;
    }

    // Opens a reader for the merged transactions file.
    public BufferedReader openMergedTransactions(Path path) throws IOException {
        return Files.newBufferedReader(path);
    }

    // Parses a single transaction line into a TransactionRecord.
    public TransactionRecord parseTransaction(String line, int lineNumber) {
        if (line.length() < 2) {
            throw new IllegalArgumentException("transaction line too short");
        }
        String code = line.substring(0, 2);
        int at = 3;
        if (TransactionRecord.END_SESSION.equals(code))
        {
            return new TransactionRecord(code, "", "", "", "", "", 0L, line, lineNumber);
        }

        if (TransactionRecord.CREATE.equals(code) || TransactionRecord.DELETE.equals(code) || TransactionRecord.ADD_CREDIT.equals(code))
        {
            requireLength(line, at + USERNAME_SIZE + 1 + ACCOUNT_TYPE_SIZE + 1 + CREDIT_SIZE);
            String username = extractField(line, at, USERNAME_SIZE).trim();
            at += USERNAME_SIZE + 1;
            String type = extractField(line, at, ACCOUNT_TYPE_SIZE).trim();
            at += ACCOUNT_TYPE_SIZE + 1;
            long credit = parseMoney(extractField(line, at, CREDIT_SIZE));
            return new TransactionRecord(code, username, type, "", "", "", credit, line, lineNumber);
        }

        if (TransactionRecord.SELL.equals(code))
        {
            requireLength(line, at + GAME_TITLE_LIMIT + 1 + USERNAME_SIZE + 1 + PRICE_SIZE);
            String title = extractField(line, at, GAME_TITLE_LIMIT).trim();
            at += GAME_TITLE_LIMIT + 1;
            String seller = extractField(line, at, USERNAME_SIZE).trim();
            at += USERNAME_SIZE + 1;
            long price = parseMoney(extractField(line, at, PRICE_SIZE));
            return new TransactionRecord(code, "", "", title, seller, "", price, line, lineNumber);
        }

        if (TransactionRecord.BUY.equals(code))
        {
            requireLength(line, at + GAME_TITLE_LIMIT + 1 + USERNAME_SIZE + 1 + USERNAME_SIZE);
            String title = extractField(line, at, GAME_TITLE_LIMIT).trim();
            at += GAME_TITLE_LIMIT + 1;
            String seller = extractField(line, at, USERNAME_SIZE).trim();
            at += USERNAME_SIZE + 1;
            String buyer = extractField(line, at, USERNAME_SIZE).trim();
            at += USERNAME_SIZE + 1;
            String priceText = extractField(line, at, PRICE_SIZE).trim();
            long price = priceText.isEmpty() ? 0L : parseMoney(priceText);
            return new TransactionRecord(code, "", "", title, seller, buyer, price, line, lineNumber);
        }

        if (TransactionRecord.REFUND.equals(code))
        {
            requireLength(line, at + USERNAME_SIZE + 1 + USERNAME_SIZE + 1 + CREDIT_SIZE);
            String buyer = extractField(line, at, USERNAME_SIZE).trim();
            at += USERNAME_SIZE + 1;
            String seller = extractField(line, at, USERNAME_SIZE).trim();
            at += USERNAME_SIZE + 1;
            long credit = parseMoney(extractField(line, at, CREDIT_SIZE));
            return new TransactionRecord(code, "", "", "", seller, buyer, credit, line, lineNumber);
        }

        throw new IllegalArgumentException("unknown transaction code '" + code + "'");
    }

    // Writes all user accounts and an END marker to a file.
    public void writeAccounts(Path path, List<UserAccount> accounts) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(path)) {
            for (UserAccount a : accounts) {
                writer.write(padRight(a.getUsername(), USERNAME_SIZE) + " "
                        + padRight(a.getAccountType(), ACCOUNT_TYPE_SIZE) + " "
                        + formatMoney(a.getCreditCents(), CREDIT_SIZE) + "\n");
            }
            writer.write(END_MARK + "\n");
        }
    }

    // Writes all game listings and an END marker to a file.
    public void writeListings(Path path, List<GameListing> listings) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(path)) {
            for (GameListing g : listings) {
                writer.write(padRight(g.getGameTitle(), GAME_TITLE_LIMIT) + " "
                        + padRight(g.getSellerName(), USERNAME_SIZE) + " "
                        + formatMoney(g.getPriceCents(), PRICE_SIZE) + "\n");
            }
            writer.write(END_MARK + "\n");
        }
    }

    // Writes all game ownership records and an END marker to a file.
    public void writeCollections(Path path, List<UserOwnsGame> collections) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(path)) {
            for (UserOwnsGame c : collections) {
                writer.write(padRight(c.getGameTitle(), GAME_TITLE_LIMIT) + " "
                        + padRight(c.getOwnerUsername(), USERNAME_SIZE) + "\n");
            }
            writer.write(END_MARK + "\n");
        }
    }

    // Ensures a line has at least the required number of characters.
    private void requireLength(String line, int needed) {
        if (line.length() < needed) {
            throw new IllegalArgumentException("record too short (expected at least " + needed
                    + " characters, found " + line.length() + ")");
        }
    }

    // Extracts a slice up to width characters starting at start.
    private String extractField(String line, int start, int width) {
        if (start >= line.length()) {
            return "";
        }
        return line.substring(start, Math.min(line.length(), start + width));
    }

    // Converts a dollars.cents string into total cents.
    private long parseMoney(String text) {
        String t = text.trim();
        int dot = t.indexOf('.');
        if (dot < 0) {
            throw new NumberFormatException("amount '" + t + "' must have the form dollars.cents");
        }
        String dollars = t.substring(0, dot);
        String cents = t.substring(dot + 1);
        if (dollars.isEmpty()) {
            dollars = "0";
        }
        if (!dollars.matches("\\d+") || !cents.matches("\\d\\d")) {
            throw new NumberFormatException("invalid amount '" + t + "'");
        }
        return Long.parseLong(dollars) * 100 + Long.parseLong(cents);
    }

    // Formats cents into a zero-padded fixed-width dollars.cents string.
    private String formatMoney(long cents, int width) {
        if (cents < 0) {
            throw new IllegalArgumentException("negative amount " + cents);
        }
        String s = String.format("%d.%02d", cents / 100, cents % 100);
        if (s.length() > width) {
            throw new IllegalArgumentException("amount " + s + " does not fit in " + width + " characters");
        }
        StringBuilder sb = new StringBuilder();
        for (int i = s.length(); i < width; i++) {
            sb.append('0');
        }
        return sb.append(s).toString();
    }

    // Pads or truncates text to an exact fixed width.
    private String padRight(String text, int width) {
        if (text.length() >= width) {
            return text.substring(0, width);
        }
        StringBuilder sb = new StringBuilder(text);
        while (sb.length() < width) {
            sb.append(' ');
        }
        return sb.toString();
    }
}

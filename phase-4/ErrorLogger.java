import java.io.PrintStream;
import java.nio.file.Path;

// Prints fatal and constraint error messages to a PrintStream.
public class ErrorLogger {
    private final PrintStream output;

    // Sets the output stream for error messages.
    public ErrorLogger(PrintStream output) {
        this.output = output;
    }

    // Logs a fatal error that stops execution.
    public void logFatal(String type, String description, Path file) {
        String where = (file == null) ? "" : " (file: " + file + ")";
        output.println("ERROR: Fatal " + type + ": " + description + where);
        output.flush();
    }

    // Logs a failed transaction constraint and continues processing.
    public void logConstraint(String description, TransactionRecord record) {
        output.println("ERROR: Failed Constraint: " + description
                + " (line " + record.getLineNumber() + ": " + record.getOriginalLine() + ")");
        output.flush();
    }
}

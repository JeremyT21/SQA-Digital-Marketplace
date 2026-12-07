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
    public void logFatal(String type, String description, Path file)
    {
        String message = "error fatal " + type + " " + description;
        if (file != null)
        {
            message = message + " file " + file;
        }
        output.println(plainText(message));
        output.flush();
    }

    // Logs a failed transaction constraint and continues processing.
    public void logConstraint(String description, TransactionRecord record)
    {
        String message = "error failed constraint " + description
                + " line " + record.getLineNumber() + " record " + record.getOriginalLine();
        output.println(plainText(message));
        output.flush();
    }

    //keep program messages lowercase with single spaces and no symbols
    private String plainText(String text)
    {
        StringBuilder result = new StringBuilder();
        boolean previousWasSpace = true;
        for (int index = 0; index < text.length(); index++)
        {
            char character = Character.toLowerCase(text.charAt(index));
            if (Character.isLetterOrDigit(character))
            {
                result.append(character);
                previousWasSpace = false;
            }
            else if (!previousWasSpace)
            {
                result.append(' ');
                previousWasSpace = true;
            }
        }
        return result.toString().trim();
    }
}

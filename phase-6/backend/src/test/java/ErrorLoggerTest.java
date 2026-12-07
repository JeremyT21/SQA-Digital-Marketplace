import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

//statement coverage tests for ErrorLogger, test names follow ErrorLogger_method_number
class ErrorLoggerTest
{
    private ByteArrayOutputStream bytes;
    private ErrorLogger logger;

    @BeforeEach
    void setUp()
    {
        bytes = new ByteArrayOutputStream();
        logger = new ErrorLogger(new PrintStream(bytes, true, StandardCharsets.UTF_8));
    }

    //ErrorLogger constructor
    @Test
    void ErrorLogger_ErrorLogger_01()
    {
        logger.logFatal("arguments", "usage", null);
        assertEquals("error fatal arguments usage" + System.lineSeparator(), output());
    }

    //logFatal with a file, runs the if body
    @Test
    void ErrorLogger_logFatal_01()
    {
        logger.logFatal("bad file:", "cannot read", Path.of("data", "tx.txt"));
        assertEquals("error fatal bad file cannot read file data tx txt" + System.lineSeparator(),
                output());
    }

    //logFatal without a file, skips the if body
    @Test
    void ErrorLogger_logFatal_02()
    {
        logger.logFatal("bad line:", "line 3: oops", null);
        assertEquals("error fatal bad line line 3 oops" + System.lineSeparator(), output());
    }

    //logConstraint
    @Test
    void ErrorLogger_logConstraint_01()
    {
        TransactionRecord record = new TransactionRecord("06", "missing", "BS", "", "", "", 1000,
                "06 missing BS 000010.00", 7);
        logger.logConstraint("account 'missing' does not exist", record);
        assertEquals("error failed constraint account missing does not exist line 7 record 06 missing bs 000010 00"
                + System.lineSeparator(), output());
    }

    //plainText through logFatal, lowercases and collapses repeated symbols
    @Test
    void ErrorLogger_plainText_01()
    {
        logger.logFatal("BAD  FILE!!", "Can't open", null);
        assertEquals("error fatal bad file can t open" + System.lineSeparator(), output());
    }

    //plainText through logFatal, trims a trailing symbol
    @Test
    void ErrorLogger_plainText_02()
    {
        logger.logFatal("type", "ends with a period.", null);
        assertEquals("error fatal type ends with a period" + System.lineSeparator(), output());
    }

    private String output()
    {
        return bytes.toString(StandardCharsets.UTF_8);
    }
}

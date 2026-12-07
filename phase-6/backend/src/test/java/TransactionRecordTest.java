import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

//statement coverage tests for TransactionRecord, test names follow TransactionRecord_method_number
class TransactionRecordTest
{
    private final TransactionRecord record = new TransactionRecord("03", "carol", "SS", "Zelda",
            "alice", "bob", 2500, "03 Zelda alice bob 2500", 12);

    //TransactionRecord constructor
    @Test
    void TransactionRecord_TransactionRecord_01()
    {
        assertEquals("03", record.getCode());
        assertEquals("carol", record.getUsername());
        assertEquals("SS", record.getAccountType());
        assertEquals("Zelda", record.getGameTitle());
        assertEquals("alice", record.getSellerName());
        assertEquals("bob", record.getBuyerName());
        assertEquals(2500, record.getAmountCents());
        assertEquals("03 Zelda alice bob 2500", record.getOriginalLine());
        assertEquals(12, record.getLineNumber());
    }

    //getLineNumber
    @Test
    void TransactionRecord_getLineNumber_01()
    {
        assertEquals(12, record.getLineNumber());
    }

    //getOriginalLine
    @Test
    void TransactionRecord_getOriginalLine_01()
    {
        assertEquals("03 Zelda alice bob 2500", record.getOriginalLine());
    }

    //getAmountCents
    @Test
    void TransactionRecord_getAmountCents_01()
    {
        assertEquals(2500, record.getAmountCents());
    }

    //getBuyerName
    @Test
    void TransactionRecord_getBuyerName_01()
    {
        assertEquals("bob", record.getBuyerName());
    }

    //getSellerName
    @Test
    void TransactionRecord_getSellerName_01()
    {
        assertEquals("alice", record.getSellerName());
    }

    //getGameTitle
    @Test
    void TransactionRecord_getGameTitle_01()
    {
        assertEquals("Zelda", record.getGameTitle());
    }

    //getAccountType
    @Test
    void TransactionRecord_getAccountType_01()
    {
        assertEquals("SS", record.getAccountType());
    }

    //getUsername
    @Test
    void TransactionRecord_getUsername_01()
    {
        assertEquals("carol", record.getUsername());
    }

    //getCode
    @Test
    void TransactionRecord_getCode_01()
    {
        assertEquals("03", record.getCode());
    }

    //the code constants
    @Test
    void TransactionRecord_constants_01()
    {
        assertEquals("00", TransactionRecord.END_SESSION);
        assertEquals("01", TransactionRecord.CREATE);
        assertEquals("02", TransactionRecord.DELETE);
        assertEquals("03", TransactionRecord.SELL);
        assertEquals("04", TransactionRecord.BUY);
        assertEquals("05", TransactionRecord.REFUND);
        assertEquals("06", TransactionRecord.ADD_CREDIT);
    }
}

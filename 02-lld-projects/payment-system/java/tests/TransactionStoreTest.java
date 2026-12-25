import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class TransactionStoreTest {

    @Test
    public void testSaveAndRetrieveTransactionRecord() {
        TransactionStore store = new TransactionStore();
        PaymentRequest request = new PaymentRequest("req1", new Money(100L, "USD"), new PaymentMethod(), "idem1");
        TransactionStore.TransactionRecord record = new TransactionStore.TransactionRecord("tx1", request, PaymentStatus.CREATED);
        
        store.save(record);
        
        TransactionStore.TransactionRecord retrieved = store.get("tx1");
        Assertions.assertNotNull(retrieved);
        Assertions.assertEquals("tx1", retrieved.txId);
        Assertions.assertEquals(PaymentStatus.CREATED, retrieved.status);
        Assertions.assertEquals(1, store.count());
    }

    @Test
    public void testGetStatusForNonExistentTransactionReturnsNull() {
        TransactionStore store = new TransactionStore();
        
        PaymentStatus status = store.getStatus("non_existent_id");
        
        Assertions.assertNull(status);
        Assertions.assertEquals(0, store.count());
    }

    @Test
    public void testUpdateExistingTransactionStatus() {
        TransactionStore store = new TransactionStore();
        PaymentRequest request = new PaymentRequest("req1", new Money(100L, "USD"), new PaymentMethod(), "idem1");
        TransactionStore.TransactionRecord record = new TransactionStore.TransactionRecord("tx1", request, PaymentStatus.CREATED);
        
        store.save(record);
        
        // Update status
        record.status = PaymentStatus.SUCCEEDED;
        store.save(record);
        
        Assertions.assertEquals(PaymentStatus.SUCCEEDED, store.getStatus("tx1"));
        Assertions.assertEquals(1, store.count());
    }
}

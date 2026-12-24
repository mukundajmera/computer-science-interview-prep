import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class KeyBlockAllocatorV2Test {

    @Test
    public void testNextIdReturnsSequentialValues() {
        KeyBlockAllocatorV2 allocator = new KeyBlockAllocatorV2(100L, 5, 1);
        
        Assertions.assertEquals(100L, allocator.nextId());
        Assertions.assertEquals(101L, allocator.nextId());
        Assertions.assertEquals(102L, allocator.nextId());
    }

    @Test
    public void testConstructorRejectsInvalidBlockSize() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new KeyBlockAllocatorV2(100L, 0, 1);
        });
    }

    @Test
    public void testExhaustionThrowsExceptionWhenMaxBlocksReached() {
        // Allocate 1 block of size 2, then try to get 3rd ID
        KeyBlockAllocatorV2 allocator = new KeyBlockAllocatorV2(100L, 2, 1);
        
        allocator.nextId(); // 100
        allocator.nextId(); // 101
        
        Assertions.assertEquals(1, allocator.getBlocksAllocated());
        Assertions.assertThrows(IllegalStateException.class, () -> {
            allocator.nextId();
        });
    }
}

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PermissionTest {

    @Test
    public void testPermissionOctalConversion() {
        // 7 = 111 (rwx)
        Permission p = Permission.fromOctal(7);
        Assertions.assertEquals(true, p.canRead());
        Assertions.assertEquals(true, p.canWrite());
        Assertions.assertEquals(true, p.canExecute());
        Assertions.assertEquals(7, p.toOctal());

        // 4 = 100 (r--)
        Permission p2 = Permission.fromOctal(4);
        Assertions.assertEquals(true, p2.canRead());
        Assertions.assertEquals(false, p2.canWrite());
        Assertions.assertEquals(false, p2.canExecute());
    }

    @Test
    public void testBoundaryOctalValues() {
        // Test minimum boundary (0)
        Permission pMin = Permission.fromOctal(0);
        Assertions.assertEquals(false, pMin.canRead());
        Assertions.assertEquals(false, pMin.canWrite());
        Assertions.assertEquals(false, pMin.canExecute());
        Assertions.assertEquals(0, pMin.toOctal());
    }

    @Test
    public void testInvalidOctalThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            Permission.fromOctal(8);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            Permission.fromOctal(-1);
        });
    }
}

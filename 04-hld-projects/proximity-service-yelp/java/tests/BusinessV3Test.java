import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class BusinessV3Test {

    @Test
    public void testBusinessConstructorAndGetters() {
        BusinessV3 b = new BusinessV3("b1", 37.77, -122.42, "Restaurant", 4.5, true);
        
        Assertions.assertEquals("b1", b.getId());
        Assertions.assertEquals(37.77, b.getLat());
        Assertions.assertEquals(-122.42, b.getLon());
        Assertions.assertEquals("Restaurant", b.getCategory());
        Assertions.assertEquals(4.5, b.getRating());
        Assertions.assertEquals(true, b.isOpenNow());
    }

    @Test
    public void testThreeArgumentConstructorDefaults() {
        BusinessV3 b = new BusinessV3("b2", 34.05, -118.24);
        
        Assertions.assertEquals("b2", b.getId());
        Assertions.assertEquals(34.05, b.getLat());
        Assertions.assertEquals(-118.24, b.getLon());
        Assertions.assertEquals("", b.getCategory());
        Assertions.assertEquals(0.0, b.getRating());
        Assertions.assertEquals(true, b.isOpenNow());
    }

    @Test
    public void testBusinessWithEmptyId() {
        // The class does not explicitly forbid empty strings in the constructor,
        // so we verify it handles them as valid data.
        BusinessV3 b = new BusinessV3("", 0.0, 0.0);
        
        Assertions.assertEquals("", b.getId());
        Assertions.assertEquals(0.0, b.getLat());
        Assertions.assertEquals(0.0, b.getLon());
    }
}

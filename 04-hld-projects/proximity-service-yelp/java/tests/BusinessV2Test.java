import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class BusinessV2Test {

    @Test
    public void testFullConstructorSetsAllFieldsCorrectly() {
        BusinessV2 b = new BusinessV2("id123", 45.0, -90.0, "Restaurant", 4.5, false);
        
        Assertions.assertEquals("id123", b.getId());
        Assertions.assertEquals(45.0, b.getLat());
        Assertions.assertEquals(-90.0, b.getLon());
        Assertions.assertEquals("Restaurant", b.getCategory());
        Assertions.assertEquals(4.5, b.getRating());
        Assertions.assertEquals(false, b.isOpenNow());
    }

    @Test
    public void testMinimalConstructorSetsDefaults() {
        BusinessV2 b = new BusinessV2("id456", 10.0, 20.0);
        
        Assertions.assertEquals("id456", b.getId());
        Assertions.assertEquals("", b.getCategory());
        Assertions.assertEquals(0.0, b.getRating());
        Assertions.assertEquals(true, b.isOpenNow());
    }

    @Test
    public void testBoundaryValuesForCoordinates() {
        // Testing extreme valid coordinates
        BusinessV2 b = new BusinessV2("pole", 90.0, 180.0, "Arctic", 5.0, true);
        
        Assertions.assertEquals(90.0, b.getLat());
        Assertions.assertEquals(180.0, b.getLon());
        Assertions.assertNotEquals(null, b.getId());
    }
}

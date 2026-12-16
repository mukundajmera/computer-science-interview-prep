import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class CompartmentTest {

    @Test
    public void testCompartmentInitialization() {
        Compartment compartment = new Compartment("C1", PackageSize.SMALL);
        Assertions.assertEquals("C1", compartment.getId());
        Assertions.assertEquals(PackageSize.SMALL, compartment.getSize());
        Assertions.assertTrue(compartment.isAvailable());
    }

    @Test
    public void testMarkOccupiedAndAvailable() {
        Compartment compartment = new Compartment("C2", PackageSize.MEDIUM);
        compartment.markOccupied();
        Assertions.assertEquals(CompartmentStatus.OCCUPIED, compartment.getStatus());
        Assertions.assertFalse(compartment.isAvailable());
        
        compartment.markAvailable();
        Assertions.assertTrue(compartment.isAvailable());
    }

    @Test
    public void testMarkInServiceOnlyAffectsOutOfService() {
        Compartment compartment = new Compartment("C3", PackageSize.LARGE);
        
        // Test that marking in service while already available does nothing to status
        compartment.markInService();
        Assertions.assertEquals(CompartmentStatus.AVAILABLE, compartment.getStatus());
        
        // Test that marking out of service then back in service works
        compartment.markOutOfService();
        Assertions.assertEquals(CompartmentStatus.OUT_OF_SERVICE, compartment.getStatus());
        
        compartment.markInService();
        Assertions.assertEquals(CompartmentStatus.AVAILABLE, compartment.getStatus());
    }
}

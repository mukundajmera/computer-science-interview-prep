import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class ParameterizedFactoryV2Test {

    @Test
    @DisplayName("Factory builds each vehicle type from the parameter")
    void testBuildsEachType() {
        VehicleFactory factory = new VehicleFactory();
        Vehicle car = factory.createVehicle(VehicleType.CAR, "Civic");
        Vehicle bike = factory.createVehicle(VehicleType.MOTORCYCLE, "Ducati");
        Vehicle truck = factory.createVehicle(VehicleType.TRUCK, "20");
        assertTrue(car instanceof Car);
        assertTrue(bike instanceof Motorcycle);
        assertTrue(truck instanceof Truck);
        assertEquals(4, car.getWheels());
        assertEquals(2, bike.getWheels());
        assertEquals("Truck: 20 tons", truck.getType());
    }

    @Test
    @DisplayName("Truck wheel count changes above ten tons")
    void testTruckWheelBoundary() {
        VehicleFactory factory = new VehicleFactory();
        assertEquals(6, factory.createTruck(10).getWheels());
        assertEquals(18, factory.createTruck(11).getWheels());
    }

    @Test
    @DisplayName("Convenience methods delegate to the parameterized method")
    void testConvenienceMethods() {
        VehicleFactory factory = new VehicleFactory();
        Vehicle viaParam = factory.createVehicle(VehicleType.CAR, "A");
        Vehicle viaHelper = factory.createCar("A");
        assertEquals(viaParam.getClass(), viaHelper.getClass());
        assertEquals(viaParam.getType(), viaHelper.getType());
        assertTrue(factory.createMotorcycle("Ducati") instanceof Motorcycle);
    }

    @Test
    @DisplayName("Truck config must be an integer string")
    void testTruckConfigMustBeInteger() {
        VehicleFactory factory = new VehicleFactory();
        assertThrows(NumberFormatException.class,
            () -> factory.createVehicle(VehicleType.TRUCK, "heavy"));
    }

    @Test
    @DisplayName("A null vehicle type is rejected")
    void testNullTypeRejected() {
        VehicleFactory factory = new VehicleFactory();
        assertThrows(NullPointerException.class, () -> factory.createVehicle(null, "x"));
    }
}

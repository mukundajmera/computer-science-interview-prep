import enums.*;
import models.*;
import pricing.*;
import services.RentalService;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;

// Production classes of v3-optimized (packages enums, models, pricing, services). Compile with that folder only.
class CarRentalV3Test {

    private static final LocalDate START = LocalDate.of(2030, 1, 1);

    private RentalService service;
    private Branch branch;
    private Vehicle car;
    private Customer customer;

    @BeforeEach
    void setUp() {
        RentalService.resetInstance();
        service = RentalService.getInstance();
        branch = new Branch("B1", "Downtown", "City");
        car = new Vehicle("V1", "ABC-123", "Toyota", "Camry", VehicleType.CAR, 50.0);
        car.setCurrentBranch(branch);
        service.addVehicle(car);
        customer = service.registerCustomer("C1", "Ann", "ann@test.com", "555", "DL1");
    }

    private Vehicle addCar(String id) {
        Vehicle v = new Vehicle(id, "PLATE-" + id, "Toyota", "Yaris", VehicleType.CAR, 50.0);
        v.setCurrentBranch(branch);
        service.addVehicle(v);
        return v;
    }

    @Test
    @DisplayName("Surge follows branch inventory: full stock 1.0, half 1.2, nearly empty 1.5")
    void testInventorySurge() {
        Vehicle b = addCar("V2");
        Vehicle c = addCar("V3");
        Vehicle d = addCar("V4");
        assertEquals(1.0, service.calculateSurgeMultiplier(branch, VehicleType.CAR, START, START.plusDays(1)), 0.001);
        c.reserve();
        d.reserve();
        // 2 of 4 available = 0.5
        assertEquals(1.2, service.calculateSurgeMultiplier(branch, VehicleType.CAR, START, START.plusDays(1)), 0.001);
        b.reserve();
        // 1 of 4 available = 0.25, still above 0.2
        assertEquals(1.2, service.calculateSurgeMultiplier(branch, VehicleType.CAR, START, START.plusDays(1)), 0.001);
        car.reserve();
        // 0 of 4 available
        assertEquals(1.5, service.calculateSurgeMultiplier(branch, VehicleType.CAR, START, START.plusDays(1)), 0.001);
    }

    @Test
    @DisplayName("Manual demand wins when it is higher than inventory surge")
    void testManualDemandWins() {
        service.updateDemand(VehicleType.CAR, 2.0);
        assertEquals(2.0, service.calculateSurgeMultiplier(branch, VehicleType.CAR, START, START.plusDays(1)), 0.001);
        service.updateDemand(VehicleType.CAR, 1.1);
        assertEquals(1.1, service.calculateSurgeMultiplier(branch, VehicleType.CAR, START, START.plusDays(1)), 0.001);
    }

    @Test
    @DisplayName("No branch or no vehicles of the type gives no surge")
    void testNoSurgeEdges() {
        assertEquals(1.0, service.calculateSurgeMultiplier(null, VehicleType.CAR, START, START.plusDays(1)), 0.001);
        assertEquals(1.0, service.calculateSurgeMultiplier(branch, VehicleType.LUXURY, START, START.plusDays(1)), 0.001);
    }

    @Test
    @DisplayName("Surge multiplier scales the reservation cost")
    void testSurgeScalesCost() {
        service.updateDemand(VehicleType.CAR, 2.0);
        Reservation r = service.makeReservation(customer, car, START, START.plusDays(3), InsuranceType.NONE);
        // 50 * 3 days * 2.0
        assertEquals(300.0, r.getRentalCost(), 0.001);
    }

    @Test
    @DisplayName("Maintenance window blocks booking for overlapping dates only")
    void testMaintenanceWindow() {
        car.scheduleMaintenance(new MaintenanceWindow(START.plusDays(2), START.plusDays(4), "service"));
        assertFalse(car.isAvailableForDates(START, START.plusDays(3)));
        assertTrue(car.isAvailableForDates(START.plusDays(10), START.plusDays(12)));
        assertThrows(IllegalStateException.class,
            () -> service.makeReservation(customer, car, START, START.plusDays(3), InsuranceType.NONE));
        assertEquals(0, service.searchAvailable(VehicleType.CAR, START, START.plusDays(3)).size());
        assertEquals(1, service.searchAvailable(VehicleType.CAR, START.plusDays(10), START.plusDays(12)).size());
    }

    @Test
    @DisplayName("Late return adds a fee of twice the base price per late day")
    void testLateFee() {
        Reservation r = service.makeReservation(customer, car, START, START.plusDays(2), InsuranceType.NONE);
        service.pickupVehicle(r);
        service.returnVehicle(r, 10, null, START.plusDays(4));
        // 2 late days * 50 * 2 = 200 on top of 100
        assertEquals(200.0, r.getLateFeeCost(), 0.001);
        assertEquals(300.0, r.getTotalCost(), 0.001);
    }

    @Test
    @DisplayName("On-time return has no late fee")
    void testNoLateFee() {
        Reservation r = service.makeReservation(customer, car, START, START.plusDays(2), InsuranceType.NONE);
        service.pickupVehicle(r);
        service.returnVehicle(r, 10, null);
        assertEquals(0.0, r.getLateFeeCost(), 0.001);
        assertEquals(100.0, r.getTotalCost(), 0.001);
    }

    @Test
    @DisplayName("Loyalty points are one per 10 of the final total, rounded down")
    void testLoyaltyPoints() {
        Reservation r = service.makeReservation(customer, car, START, START.plusDays(3), InsuranceType.NONE);
        service.pickupVehicle(r);
        service.returnVehicle(r, 10, null);
        assertEquals(15, customer.getLoyaltyPoints());
        Reservation small = service.makeReservation(customer, car, START.plusDays(10), START.plusDays(11), InsuranceType.NONE);
        service.pickupVehicle(small);
        service.returnVehicle(small, 1, null);
        // 50 / 10 = 5 more
        assertEquals(20, customer.getLoyaltyPoints());
    }

    @Test
    @DisplayName("Transfer moves an available vehicle and rejects a reserved one")
    void testTransfer() {
        Branch airport = new Branch("B2", "Airport", "City");
        service.addBranch(airport);
        service.transferVehicle(car, airport);
        assertSame(airport, car.getCurrentBranch());
        assertSame(airport, service.getBranch("B2"));
        service.makeReservation(customer, car, START, START.plusDays(1), InsuranceType.NONE);
        assertThrows(IllegalStateException.class, () -> service.transferVehicle(car, branch));
    }

    @Test
    @DisplayName("Severe damage ends with the vehicle available again")
    void testSevereDamageStatusPinned() {
        // Pinned as current behavior: completeRental() runs after addDamageReport() and sets AVAILABLE.
        Reservation r = service.makeReservation(customer, car, START, START.plusDays(2), InsuranceType.NONE);
        service.pickupVehicle(r);
        service.returnVehicle(r, 10, service.reportDamage(car, "frame", DamageSeverity.SEVERE), START.plusDays(2));
        assertEquals(VehicleStatus.AVAILABLE, car.getStatus());
        assertEquals(1, car.getDamageReports().size());
    }

    @Test
    @DisplayName("Pricing classes take the surge multiplier")
    void testStrategiesWithSurge() {
        assertEquals(150.0, new DailyPricing().calculatePrice(car, 72, 1.0), 0.001);
        assertEquals(225.0, new DailyPricing().calculatePrice(car, 72, 1.5), 0.001);
        // 1 week at 50 * 7 * 0.85 = 297.5
        assertEquals(297.5, new WeeklyPricing().calculatePrice(car, 168, 1.0), 0.001);
        assertEquals(60.0, new HourlyPricing().calculatePrice(car, 12, 1.0), 0.001);
    }
}

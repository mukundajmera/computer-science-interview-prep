import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;

// Production classes of v2-extended (default package). Compile with that folder only: CarRentalTest.java
// targets the v3 API and does not compile against v2.
class CarRentalV2Test {

    private static final LocalDate START = LocalDate.of(2030, 1, 1);

    private RentalService service;
    private Vehicle car;
    private Customer customer;

    @BeforeEach
    void setUp() {
        RentalService.resetInstance();
        service = RentalService.getInstance();
        car = new Vehicle("V1", "ABC-123", "Toyota", "Camry", VehicleType.CAR, 50.0);
        service.addVehicle(car);
        customer = service.registerCustomer("C1", "Ann", "ann@test.com", "555", "DL1");
    }

    @Test
    @DisplayName("Pricing strategy follows the rental length")
    void testStrategySelection() {
        assertTrue(service.selectPricingStrategy(START, START) instanceof HourlyPricing);
        assertTrue(service.selectPricingStrategy(START, START.plusDays(3)) instanceof DailyPricing);
        assertTrue(service.selectPricingStrategy(START, START.plusDays(6)) instanceof DailyPricing);
        assertTrue(service.selectPricingStrategy(START, START.plusDays(7)) instanceof WeeklyPricing);
    }

    @Test
    @DisplayName("Daily price is base price times days; insurance adds its daily cost")
    void testDailyCostWithInsurance() {
        Reservation r = service.makeReservation(customer, car, START, START.plusDays(3), InsuranceType.PREMIUM);
        assertEquals(150.0, r.getRentalCost(), 0.001);
        assertEquals(90.0, r.getInsuranceCost(), 0.001);
        assertEquals(240.0, r.getTotalCost(), 0.001);
    }

    @Test
    @DisplayName("Weekly price applies the 15 percent discount to whole weeks")
    void testWeeklyDiscount() {
        // 8 days: 1 week at 50 * 7 * 0.85 = 297.5, plus 1 day at 50
        Reservation r = service.makeReservation(customer, car, START, START.plusDays(8), InsuranceType.NONE);
        assertEquals(347.5, r.getRentalCost(), 0.001);
    }

    @Test
    @DisplayName("Same-day rental is billed as 24 hourly units")
    void testSameDayHourlyPinned() {
        // Pinned as current behavior: 50 * 0.1 * 24 = 120, which is more than a one-day rental at 50.
        Reservation r = service.makeReservation(customer, car, START, START, InsuranceType.NONE);
        assertEquals(120.0, r.getRentalCost(), 0.001);
    }

    @Test
    @DisplayName("Vehicle type multiplier scales the base price")
    void testTypeMultiplier() {
        Vehicle suv = new Vehicle("V2", "SUV-1", "Honda", "CR-V", VehicleType.SUV, 100.0);
        assertEquals(130.0, suv.getBasePrice(), 0.001);
    }

    @Test
    @DisplayName("A reserved vehicle cannot be booked twice")
    void testDoubleBooking() {
        service.makeReservation(customer, car, START, START.plusDays(2), InsuranceType.NONE);
        assertThrows(IllegalStateException.class,
            () -> service.makeReservation(customer, car, START, START.plusDays(2), InsuranceType.NONE));
    }

    @Test
    @DisplayName("Damage cost is the part insurance does not cover")
    void testDamageCoverage() {
        Reservation basic = service.makeReservation(customer, car, START, START.plusDays(2), InsuranceType.BASIC);
        service.pickupVehicle(basic);
        DamageReport report = service.reportDamage(car, "dent", DamageSeverity.MODERATE);
        service.returnVehicle(basic, 100, report);
        // MODERATE 500, BASIC covers 50 percent
        assertEquals(250.0, basic.getDamageCost(), 0.001);
        assertEquals(100.0 + 30.0 + 250.0, basic.getTotalCost(), 0.001);
        assertEquals(ReservationStatus.COMPLETED, basic.getStatus());
        assertEquals(100, car.getMileage());
    }

    @Test
    @DisplayName("Premium insurance covers all damage; no insurance covers none")
    void testCoverageExtremes() {
        Reservation premium = service.makeReservation(customer, car, START, START.plusDays(1), InsuranceType.PREMIUM);
        service.pickupVehicle(premium);
        service.returnVehicle(premium, 10, service.reportDamage(car, "scratch", DamageSeverity.MINOR));
        assertEquals(0.0, premium.getDamageCost(), 0.001);

        Reservation none = service.makeReservation(customer, car, START, START.plusDays(1), InsuranceType.NONE);
        service.pickupVehicle(none);
        service.returnVehicle(none, 10, service.reportDamage(car, "scratch", DamageSeverity.MINOR));
        assertEquals(100.0, none.getDamageCost(), 0.001);
    }

    @Test
    @DisplayName("Cancel frees the vehicle; an active rental cannot be cancelled")
    void testCancel() {
        Reservation r = service.makeReservation(customer, car, START, START.plusDays(2), InsuranceType.NONE);
        assertFalse(car.isAvailable());
        service.cancelReservation(r);
        assertEquals(ReservationStatus.CANCELLED, r.getStatus());
        assertTrue(car.isAvailable());

        Reservation active = service.makeReservation(customer, car, START, START.plusDays(2), InsuranceType.NONE);
        service.pickupVehicle(active);
        service.cancelReservation(active);
        assertEquals(ReservationStatus.ACTIVE, active.getStatus());
    }

    @Test
    @DisplayName("Returning a reservation that was never picked up changes nothing")
    void testReturnWithoutPickup() {
        Reservation r = service.makeReservation(customer, car, START, START.plusDays(2), InsuranceType.NONE);
        service.returnVehicle(r, 50, null);
        assertEquals(ReservationStatus.CONFIRMED, r.getStatus());
        assertEquals(0, car.getMileage());
    }

    @Test
    @DisplayName("Severe damage sends the vehicle to maintenance, then completeRental frees it")
    void testSevereDamageStatusPinned() {
        // Pinned as current behavior: completeRental() runs after addDamageReport() and sets AVAILABLE.
        Reservation r = service.makeReservation(customer, car, START, START.plusDays(2), InsuranceType.NONE);
        service.pickupVehicle(r);
        service.returnVehicle(r, 10, service.reportDamage(car, "frame", DamageSeverity.SEVERE));
        assertEquals(VehicleStatus.AVAILABLE, car.getStatus());
        assertEquals(1, car.getDamageReports().size());
    }

    @Test
    @DisplayName("Search by type and by price range only returns available vehicles")
    void testSearch() {
        Vehicle suv = new Vehicle("V2", "SUV-1", "Honda", "CR-V", VehicleType.SUV, 60.0);
        service.addVehicle(suv);
        assertEquals(1, service.searchAvailable(VehicleType.SUV).size());
        assertEquals(2, service.searchAvailableByPriceRange(40, 100).size());
        List<Vehicle> cheap = service.searchAvailableByPriceRange(40, 60);
        assertEquals(1, cheap.size());
        assertSame(car, cheap.get(0));
        service.makeReservation(customer, car, START, START.plusDays(1), InsuranceType.NONE);
        assertEquals(0, service.searchAvailable(VehicleType.CAR).size());
    }

    @Test
    @DisplayName("Payment is processed for the reservation total and can be refunded")
    void testPayment() {
        Reservation r = service.makeReservation(customer, car, START, START.plusDays(2), InsuranceType.NONE);
        r.processPayment("CARD");
        assertEquals(100.0, r.getPayment().getAmount(), 0.001);
        assertEquals(PaymentStatus.COMPLETED, r.getPayment().getStatus());
        r.getPayment().refund();
        assertEquals(PaymentStatus.REFUNDED, r.getPayment().getStatus());
    }
}

package v2_extended;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.time.LocalDateTime;

/**
 * Tests for the v2-extended track of parking-lot (Java).
 *
 * v2 adds the Payment/PaymentMethod/PaymentStatus model and a PricingStrategy
 * family (HourlyPricing, FlatRatePricing, TieredPricing, WeekendPricing,
 * LostTicketPricing). It has no reservations (those are Python v2 only).
 */
class ParkingLotV2Test {

    @BeforeEach
    void setUp() {
        ParkingLot.resetInstance();
    }

    @AfterEach
    void tearDown() {
        ParkingLot.resetInstance();
    }

    private static Ticket freshCarTicket() {
        ParkingSpot spot = new ParkingSpot("F1-C001", SpotType.COMPACT_SPOT, 1);
        Car car = new Car("C-001");
        spot.park(car);
        return new Ticket(car, spot);
    }

    /** Age a ticket's entry time so getDurationHours reports the given hours. */
    private static void age(Ticket ticket, long hours) throws Exception {
        Field f = Ticket.class.getDeclaredField("entryTime");
        f.setAccessible(true);
        f.set(ticket, LocalDateTime.now().minusHours(hours));
    }

    // ---- pricing strategies

    @Test
    void hourlyPricingDefaultsToOneTwoFour() throws Exception {
        Ticket ticket = freshCarTicket();
        age(ticket, 3);
        assertEquals(6.0, new HourlyPricing().calculateFee(ticket));
        assertEquals("Hourly", new HourlyPricing().getStrategyName());
    }

    @Test
    void hourlyPricingAcceptsCustomRates() throws Exception {
        Ticket ticket = freshCarTicket();
        age(ticket, 2);
        assertEquals(10.0, new HourlyPricing(1.0, 5.0, 9.0).calculateFee(ticket));
    }

    @Test
    void flatRateChargesPerStartedDay() throws Exception {
        // Pinned as current behavior: FlatRate charges the daily rate per
        // started 24h day (hours / 24 rounded up), minimum one day.
        Ticket ticket = freshCarTicket();
        age(ticket, 30); // 2 started days
        assertEquals(30.0, new FlatRatePricing(15.0).calculateFee(ticket));

        Ticket short_ = freshCarTicket();
        age(short_, 2); // 1 started day
        assertEquals(15.0, new FlatRatePricing(15.0).calculateFee(short_));

        Ticket fresh = freshCarTicket(); // 0 hours still bills one day
        assertEquals(15.0, new FlatRatePricing(15.0).calculateFee(fresh));
    }

    @Test
    void tieredPricingBuildsUpAndCapsAtTheDailyMax() throws Exception {
        Ticket ticket = freshCarTicket();
        TieredPricing tiered = new TieredPricing(5.0, 2.0, 20.0);

        age(ticket, 1);
        assertEquals(5.0, tiered.calculateFee(ticket)); // first hour only

        age(ticket, 4);
        assertEquals(11.0, tiered.calculateFee(ticket)); // 5 + 3*2

        age(ticket, 20);
        assertEquals(20.0, tiered.calculateFee(ticket)); // 5 + 19*2 = 43, capped at one day

        age(ticket, 30);
        assertEquals(40.0, tiered.calculateFee(ticket)); // two-day cap: 2 * 20
    }

    @Test
    void weekendPricingMultipliesOnlyOnWeekends() throws Exception {
        // Constant-fee delegate so only the entry day-of-week matters.
        PricingStrategy constant10 = new PricingStrategy() {
            public double calculateFee(Ticket t) { return 10.0; }
            public String getStrategyName() { return "constant"; }
        };
        WeekendPricing weekend = new WeekendPricing(constant10, 1.5);

        Ticket ticket = freshCarTicket();
        Field f = Ticket.class.getDeclaredField("entryTime");
        f.setAccessible(true);
        LocalDateTime base = (LocalDateTime) f.get(ticket);

        // Walk to the next Saturday (day 6): the multiplier applies.
        LocalDateTime saturday = base.plusDays((6 - base.getDayOfWeek().getValue() + 7) % 7);
        f.set(ticket, saturday);
        assertEquals(15.0, weekend.calculateFee(ticket));

        // Sunday (day 7) is a weekend day too.
        LocalDateTime sunday = base.plusDays((7 - base.getDayOfWeek().getValue() + 7) % 7);
        f.set(ticket, sunday);
        assertEquals(15.0, weekend.calculateFee(ticket));

        // Walk to the next Monday (day 1): the base fee comes through.
        LocalDateTime monday = base.plusDays((1 - base.getDayOfWeek().getValue() + 7) % 7);
        f.set(ticket, monday);
        assertEquals(10.0, weekend.calculateFee(ticket));
    }

    @Test
    void lostTicketPricingChargesThePenalty() throws Exception {
        Ticket ticket = freshCarTicket();
        age(ticket, 3);
        assertEquals(50.0, new LostTicketPricing(50.0).calculateFee(ticket));
    }

    // ---- payments

    @Test
    void paymentProcessesToCompleted() {
        Payment payment = new Payment(freshCarTicket(), 12.5, PaymentMethod.CREDIT_CARD);
        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        assertTrue(payment.process());
        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
        assertEquals(12.5, payment.getAmount());
        assertEquals(PaymentMethod.CREDIT_CARD, payment.getMethod());
        assertNotNull(payment.getPaymentId());
    }

    @Test
    void refundOnlyWorksAfterProcessing() {
        Payment payment = new Payment(freshCarTicket(), 12.5, PaymentMethod.CASH);
        assertFalse(payment.refund());
        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        payment.process();
        assertTrue(payment.refund());
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        // Pinned as current behavior: process() has no status guard, so a
        // refunded payment can be re-completed.
        assertTrue(payment.process());
        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
    }

    @Test
    void paymentMethodsAreExactlyFour() {
        // Pinned as current behavior: Java v2 adds MOBILE_PAYMENT on top of
        // the Python three.
        StringBuilder names = new StringBuilder();
        for (PaymentMethod pm : PaymentMethod.values()) {
            if (names.length() > 0) names.append(',');
            names.append(pm.name());
        }
        assertEquals("CASH,CREDIT_CARD,DEBIT_CARD,MOBILE_PAYMENT", names.toString());
    }

    @Test
    void v2HasNoReservations() {
        // Pinned as current behavior: Java v2 adds payments and pricing
        // strategies but no reserve_spot (Python v2 has one).
        for (java.lang.reflect.Method m : ParkingLot.class.getDeclaredMethods()) {
            if (m.getName().toLowerCase().contains("reserv")) fail(m.getName());
        }
    }
}

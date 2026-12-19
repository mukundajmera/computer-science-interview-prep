import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class BookingSystemTest {

    @Test
    void newBookingSystemStartsWithEmptyMoviesShowsAndNullLookups() {
        BookingSystem system = new BookingSystem();

        Assertions.assertTrue(system.getAllMovies().isEmpty());
        Assertions.assertEquals(0, system.getShowsForMovie("M1").size());
        Assertions.assertNull(system.getMovie("M1"));
        Assertions.assertNull(system.getScreen("SC1"));
        Assertions.assertNull(system.getShow("SH1"));
        Assertions.assertNull(system.getBooking("BK1"));
    }

    @Test
    void emptyAndMissingInputsReturnEmptyListsAndFalseOrNull() {
        BookingSystem system = new BookingSystem();

        List<String> emptySeats = Collections.emptyList();
        Assertions.assertEquals(0, system.getShowsForMovie("").size());
        Assertions.assertFalse(system.lockSeats("", emptySeats, ""));
        Assertions.assertNull(system.createBooking("", emptySeats, ""));
        system.displayShows("");
    }

    @Test
    void bookingOperationsRejectUnknownShowAndBookingIds() {
        BookingSystem system = new BookingSystem();

        Assertions.assertFalse(system.lockSeats("UNKNOWN_SHOW", List.of("A1"), "user1"));
        Assertions.assertNull(system.createBooking("UNKNOWN_SHOW", List.of("A1"), "user1"));
        Assertions.assertFalse(system.addSnackToBooking("UNKNOWN_BOOKING", null));
        Assertions.assertFalse(system.confirmBooking("UNKNOWN_BOOKING"));
        Assertions.assertFalse(system.cancelBooking("UNKNOWN_BOOKING"));
    }
}

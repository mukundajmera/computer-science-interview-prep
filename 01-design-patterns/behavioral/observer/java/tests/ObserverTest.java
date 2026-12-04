/**
 * Observer Pattern - v1 weather station tests without external test dependencies.
 */
import java.util.ArrayList;
import java.util.List;

public class ObserverTest {
    private static class Recorder implements Observer {
        final List<String> readings = new ArrayList<>();

        public void update(float temperature, float humidity, float pressure) {
            readings.add(temperature + "/" + humidity + "/" + pressure);
        }
    }

    public static void main(String[] args) {
        attachedObserversReceiveMeasurements();
        detachedObserverStopsReceiving();
        detachUnknownObserverIsIgnored();
        System.out.println("ObserverTest: all passed");
    }

    private static void attachedObserversReceiveMeasurements() {
        WeatherStation station = new WeatherStation();
        Recorder first = new Recorder();
        Recorder second = new Recorder();
        station.attach(first);
        station.attach(second);
        station.setMeasurements(70f, 40f, 30.5f);
        check(first.readings.equals(List.of("70.0/40.0/30.5")), "first observer reading");
        check(second.readings.equals(first.readings), "second observer reading");
    }

    private static void detachedObserverStopsReceiving() {
        WeatherStation station = new WeatherStation();
        Recorder rec = new Recorder();
        station.attach(rec);
        station.setMeasurements(1f, 2f, 3f);
        station.detach(rec);
        station.setMeasurements(4f, 5f, 6f);
        check(rec.readings.size() == 1, "detached observer must not get the second update");
    }

    private static void detachUnknownObserverIsIgnored() {
        WeatherStation station = new WeatherStation();
        Recorder rec = new Recorder();
        station.detach(new Recorder());
        station.attach(rec);
        station.setMeasurements(1f, 2f, 3f);
        check(rec.readings.size() == 1, "unknown detach must not disturb attached observers");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}

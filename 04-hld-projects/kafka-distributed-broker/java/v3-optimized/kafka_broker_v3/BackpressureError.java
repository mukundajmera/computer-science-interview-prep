package kafka_broker_v3;

/**
 * One shared back-pressure signal for the v3 package: raised when a
 * bounded buffer (transaction pending bytes, accumulator bytes) is full.
 */
public class BackpressureError extends RuntimeException {
    public BackpressureError(String message) { super(message); }
}

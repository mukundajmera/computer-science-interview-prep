/**
 * Exception thrown when a call is rejected because the circuit breaker is
 * currently OPEN or has exhausted its HALF-OPEN probe permits.
 */
public class CircuitBreakerOpenException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public CircuitBreakerOpenException(String message) {
        super(message);
    }
}

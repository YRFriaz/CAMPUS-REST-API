package uk.ac.westminster.campus.errors;

/**
 * Raised when an operation is requested against a sensor whose lifecycle
 * state forbids it (typically MAINTENANCE or OFFLINE). Mapped to HTTP
 * {@code 403 Forbidden}.
 */
public class SensorUnavailableException extends RuntimeException {

    public SensorUnavailableException(String message) {
        super(message);
    }
}

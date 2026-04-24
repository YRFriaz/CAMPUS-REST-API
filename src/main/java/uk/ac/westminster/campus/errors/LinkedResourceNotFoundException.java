package uk.ac.westminster.campus.errors;

/**
 * Raised when a request body references another resource (e.g. a roomId on
 * a sensor payload) that does not exist in the system. Mapped to HTTP
 * {@code 422 Unprocessable Entity}.
 */
public class LinkedResourceNotFoundException extends RuntimeException {

    public LinkedResourceNotFoundException(String message) {
        super(message);
    }
}

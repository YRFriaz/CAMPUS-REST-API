package uk.ac.westminster.campus.errors;

/**
 * Raised when a caller attempts to delete a room that still has at least one
 * sensor attached to it. Mapped to HTTP {@code 409 Conflict}.
 */
public class RoomNotEmptyException extends RuntimeException {

    public RoomNotEmptyException(String message) {
        super(message);
    }
}

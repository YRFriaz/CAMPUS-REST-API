package uk.ac.westminster.campus.errors;

import java.time.Instant;

/**
 * Standard error envelope returned by every {@code ExceptionMapper}.
 * <p>
 * Centralising the shape here keeps error responses consistent across the
 * whole API and means that any future changes (extra fields, localisation,
 * trace IDs, etc.) only need to happen in one place.
 */
public class ApiErrorPayload {

    private int status;
    private String error;
    private String message;
    private String timestamp;

    public ApiErrorPayload() {
    }

    public ApiErrorPayload(int status, String error, String message) {
        this.status = status;
        this.error = error;
        this.message = message;
        this.timestamp = Instant.now().toString();
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }
}

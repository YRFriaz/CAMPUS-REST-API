package uk.ac.westminster.campus.errors.mappers;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import uk.ac.westminster.campus.errors.ApiErrorPayload;
import uk.ac.westminster.campus.errors.SensorUnavailableException;

/**
 * Maps {@link SensorUnavailableException} to HTTP 403 Forbidden. The state
 * machine of the sensor refuses to accept readings while it is offline or
 * undergoing maintenance.
 */
@Provider
public class SensorUnavailableMapper implements ExceptionMapper<SensorUnavailableException> {

    @Override
    public Response toResponse(SensorUnavailableException ex) {
        ApiErrorPayload body = new ApiErrorPayload(
                Response.Status.FORBIDDEN.getStatusCode(),
                "Forbidden",
                ex.getMessage()
        );
        return Response.status(Response.Status.FORBIDDEN)
                .type(MediaType.APPLICATION_JSON)
                .entity(body)
                .build();
    }
}

package uk.ac.westminster.campus.errors.mappers;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import uk.ac.westminster.campus.errors.ApiErrorPayload;
import uk.ac.westminster.campus.errors.RoomNotEmptyException;

/**
 * Translates {@link RoomNotEmptyException} into a 409 Conflict response so
 * that callers learn the room cannot be removed while sensors remain.
 */
@Provider
public class RoomNotEmptyMapper implements ExceptionMapper<RoomNotEmptyException> {

    @Override
    public Response toResponse(RoomNotEmptyException ex) {
        ApiErrorPayload body = new ApiErrorPayload(
                Response.Status.CONFLICT.getStatusCode(),
                "Conflict",
                ex.getMessage()
        );
        return Response.status(Response.Status.CONFLICT)
                .type(MediaType.APPLICATION_JSON)
                .entity(body)
                .build();
    }
}

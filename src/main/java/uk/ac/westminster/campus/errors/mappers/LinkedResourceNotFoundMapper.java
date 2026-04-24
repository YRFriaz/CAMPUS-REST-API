package uk.ac.westminster.campus.errors.mappers;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import uk.ac.westminster.campus.errors.ApiErrorPayload;
import uk.ac.westminster.campus.errors.LinkedResourceNotFoundException;

/**
 * Maps {@link LinkedResourceNotFoundException} to HTTP 422 Unprocessable
 * Entity. The 422 status is preferred over 404 here because the URL itself
 * is valid &mdash; only the linked id inside the JSON body is wrong.
 */
@Provider
public class LinkedResourceNotFoundMapper implements ExceptionMapper<LinkedResourceNotFoundException> {

    /** RFC 4918 status code &mdash; not part of the standard JAX-RS enum. */
    private static final int UNPROCESSABLE_ENTITY = 422;

    @Override
    public Response toResponse(LinkedResourceNotFoundException ex) {
        ApiErrorPayload body = new ApiErrorPayload(
                UNPROCESSABLE_ENTITY,
                "Unprocessable Entity",
                ex.getMessage()
        );
        return Response.status(UNPROCESSABLE_ENTITY)
                .type(MediaType.APPLICATION_JSON)
                .entity(body)
                .build();
    }
}

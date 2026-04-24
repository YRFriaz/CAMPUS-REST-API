package uk.ac.westminster.campus.errors.mappers;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import uk.ac.westminster.campus.errors.ApiErrorPayload;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Catch-all mapper that prevents raw stack traces from ever leaking out of
 * the API. Anything that escapes the resource methods (and that is not
 * already a JAX-RS {@link WebApplicationException}) is logged on the server
 * and returned to the client as a generic 500 response.
 */
@Provider
public class FallbackThrowableMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = Logger.getLogger(FallbackThrowableMapper.class.getName());

    @Override
    public Response toResponse(Throwable t) {
        // Honour explicit JAX-RS responses (e.g. NotFoundException) instead of
        // re-wrapping them as a 500.
        if (t instanceof WebApplicationException) {
            return ((WebApplicationException) t).getResponse();
        }

        LOG.log(Level.SEVERE, "Unhandled exception bubbled up to the global mapper", t);

        ApiErrorPayload body = new ApiErrorPayload(
                Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(),
                "Internal Server Error",
                "Something went wrong while processing your request. Please try again later."
        );
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .type(MediaType.APPLICATION_JSON)
                .entity(body)
                .build();
    }
}

package uk.ac.westminster.campus.observability;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;

import java.io.IOException;
import java.util.logging.Logger;

/**
 * Cross-cutting access log for the API. Implements both filter contracts so
 * that a single class can record what came in and what went back out, keeping
 * resource methods free of any logging boilerplate.
 */
@Provider
public class AccessLogFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final Logger LOG = Logger.getLogger("campus.access");

    @Override
    public void filter(ContainerRequestContext requestCtx) throws IOException {
        LOG.info(() -> "--> " + requestCtx.getMethod() + " " + requestCtx.getUriInfo().getRequestUri());
    }

    @Override
    public void filter(ContainerRequestContext requestCtx,
                       ContainerResponseContext responseCtx) throws IOException {
        LOG.info(() -> "<-- " + requestCtx.getMethod()
                + " " + requestCtx.getUriInfo().getRequestUri()
                + " :: " + responseCtx.getStatus());
    }
}

package uk.ac.westminster.campus;

import jakarta.ws.rs.ApplicationPath;
import org.glassfish.jersey.server.ResourceConfig;

/**
 * JAX-RS application configuration.
 * <p>
 * Although the assignment only requires a subclass of
 * {@code jakarta.ws.rs.core.Application}, extending Jersey's
 * {@link ResourceConfig} (which itself extends Application) is the idiomatic
 * approach for embedded deployments because it lets us register packages and
 * providers programmatically.
 */
@ApplicationPath("/api/v1")
public class RestConfig extends ResourceConfig {

    public RestConfig() {
        // scan for resources, providers, mappers, filters under this package
        packages("uk.ac.westminster.campus.api",
                 "uk.ac.westminster.campus.errors.mappers",
                 "uk.ac.westminster.campus.observability");
    }
}

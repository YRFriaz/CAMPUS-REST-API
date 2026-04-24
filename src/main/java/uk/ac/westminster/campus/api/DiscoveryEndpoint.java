package uk.ac.westminster.campus.api;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Root discovery endpoint exposed at {@code GET /api/v1}.
 * <p>
 * The response intentionally embeds hyperlinks (HATEOAS) so that clients can
 * crawl the API rather than rely on out-of-band documentation.
 */
@Path("/")
@Produces(MediaType.APPLICATION_JSON)
public class DiscoveryEndpoint {

    private static final String API_NAME    = "Westminster Campus REST API";
    private static final String API_VERSION = "v1";
    private static final String CONTACT     = "campus-platform@westminster.ac.uk";

    @GET
    public Response describe() {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("name", API_NAME);
        meta.put("version", API_VERSION);
        meta.put("description", "Smart Campus sensor and room management service.");

        Map<String, String> admin = new LinkedHashMap<>();
        admin.put("contact", CONTACT);
        admin.put("organisation", "University of Westminster");
        meta.put("administrative", admin);

        Map<String, String> links = new LinkedHashMap<>();
        links.put("self", "/api/v1");
        links.put("rooms", "/api/v1/rooms");
        links.put("sensors", "/api/v1/sensors");
        meta.put("_links", links);

        return Response.ok(meta).build();
    }
}

package uk.ac.westminster.campus.api;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriBuilder;
import uk.ac.westminster.campus.domain.Room;
import uk.ac.westminster.campus.domain.Sensor;
import uk.ac.westminster.campus.errors.LinkedResourceNotFoundException;
import uk.ac.westminster.campus.repo.RoomRepository;
import uk.ac.westminster.campus.repo.SensorRepository;

import java.net.URI;
import java.util.List;

/**
 * REST resource for the {@code /sensors} collection.
 * <p>
 * Also exposes a sub-resource locator that delegates to
 * {@link ReadingsSubResource} for the {@code /{sensorId}/readings} sub-tree.
 */
@Path("/sensors")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SensorsEndpoint {

    private final SensorRepository sensorRepo = SensorRepository.get();
    private final RoomRepository   roomRepo   = RoomRepository.get();

    /**
     * {@code GET /api/v1/sensors} &mdash; optionally filter by type.
     *
     * @param type optional sensor type, e.g. {@code "Temperature"} or
     *             {@code "CO2"}; when {@code null} all sensors are returned.
     */
    @GET
    public List<Sensor> listSensors(@QueryParam("type") String type) {
        return sensorRepo.findByType(type);
    }

    /**
     * {@code POST /api/v1/sensors} &mdash; register a new sensor.
     * <p>
     * The {@code roomId} field of the payload is treated as a foreign key:
     * if the referenced room does not exist the request is rejected with
     * a 422 Unprocessable Entity response.
     */
    @POST
    public Response createSensor(Sensor incoming) {
        if (incoming == null || incoming.getId() == null || incoming.getId().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"Sensor id is required\"}")
                    .build();
        }

        final String roomId = incoming.getRoomId();
        Room parent = roomRepo.findById(roomId).orElseThrow(() ->
                new LinkedResourceNotFoundException(
                        "Cannot register sensor '" + incoming.getId()
                                + "': referenced room '" + roomId + "' does not exist."));

        // Persist the sensor and update the parent room's index list.
        sensorRepo.save(incoming);
        if (!parent.getSensorIds().contains(incoming.getId())) {
            parent.getSensorIds().add(incoming.getId());
        }

        URI location = UriBuilder.fromResource(SensorsEndpoint.class)
                .path(incoming.getId())
                .build();
        return Response.created(location).entity(incoming).build();
    }

    /**
     * Sub-resource locator. Note the lack of any HTTP method annotation:
     * JAX-RS uses this method to obtain the handler for the nested
     * {@code /readings} path and then re-dispatches to the returned object.
     */
    @Path("/{sensorId}/readings")
    public ReadingsSubResource readingsFor(@PathParam("sensorId") String sensorId) {
        if (!sensorRepo.exists(sensorId)) {
            throw new NotFoundException("No sensor registered under id '" + sensorId + "'");
        }
        return new ReadingsSubResource(sensorId);
    }
}

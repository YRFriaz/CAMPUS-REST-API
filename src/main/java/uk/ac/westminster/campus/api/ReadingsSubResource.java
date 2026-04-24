package uk.ac.westminster.campus.api;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import uk.ac.westminster.campus.domain.Sensor;
import uk.ac.westminster.campus.domain.SensorReading;
import uk.ac.westminster.campus.errors.SensorUnavailableException;
import uk.ac.westminster.campus.repo.ReadingRepository;
import uk.ac.westminster.campus.repo.SensorRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Sub-resource that handles the historical reading log for a single sensor.
 * <p>
 * This class deliberately has no class-level {@code @Path} annotation; it is
 * never registered as a top-level resource. JAX-RS instantiates it through
 * the locator method on {@link SensorsEndpoint}.
 */
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ReadingsSubResource {

    private final String sensorId;
    private final SensorRepository  sensorRepo  = SensorRepository.get();
    private final ReadingRepository readingRepo = ReadingRepository.get();

    public ReadingsSubResource(String sensorId) {
        this.sensorId = sensorId;
    }

    /** {@code GET .../readings} &mdash; full reading history for the sensor. */
    @GET
    public List<SensorReading> history() {
        return readingRepo.historyFor(sensorId);
    }

    /**
     * {@code POST .../readings} &mdash; append a new measurement.
     * <p>
     * Side effect: the {@code currentValue} on the parent {@link Sensor} is
     * refreshed so that downstream consumers always see the latest reading.
     */
    @POST
    public Response record(SensorReading incoming) {
        Sensor parent = sensorRepo.findById(sensorId).orElseThrow(() ->
                new IllegalStateException("Parent sensor disappeared mid-request: " + sensorId));

        if (Sensor.STATUS_MAINTENANCE.equalsIgnoreCase(parent.getStatus())) {
            throw new SensorUnavailableException(
                    "Sensor '" + sensorId + "' is under MAINTENANCE and cannot accept new readings.");
        }

        // Server-side defaults: id and timestamp are always trusted from the
        // server, never from the client, to avoid replay/spoofing concerns.
        if (incoming.getId() == null || incoming.getId().isBlank()) {
            incoming.setId(UUID.randomUUID().toString());
        }
        if (incoming.getTimestamp() <= 0L) {
            incoming.setTimestamp(Instant.now().toEpochMilli());
        }

        readingRepo.append(sensorId, incoming);
        parent.setCurrentValue(incoming.getValue());

        return Response.status(Response.Status.CREATED).entity(incoming).build();
    }
}

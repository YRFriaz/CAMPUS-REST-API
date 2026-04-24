package uk.ac.westminster.campus.api;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriBuilder;
import uk.ac.westminster.campus.domain.Room;
import uk.ac.westminster.campus.errors.RoomNotEmptyException;
import uk.ac.westminster.campus.repo.RoomRepository;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * REST resource for the {@code /rooms} collection.
 * <p>
 * Each instance is created per request by JAX-RS, so all persistent state is
 * delegated to {@link RoomRepository}, which is a process-wide singleton.
 */
@Path("/rooms")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class RoomsEndpoint {

    private final RoomRepository roomRepo = RoomRepository.get();

    /** {@code GET /api/v1/rooms} &mdash; full collection. */
    @GET
    public List<Room> listRooms() {
        return new ArrayList<>(roomRepo.findAll());
    }

    /** {@code POST /api/v1/rooms} &mdash; create a new room. */
    @POST
    public Response createRoom(Room incoming) {
        if (incoming == null || incoming.getId() == null || incoming.getId().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"Room id is required\"}")
                    .build();
        }
        Room saved = roomRepo.save(incoming);
        URI location = UriBuilder.fromResource(RoomsEndpoint.class).path(saved.getId()).build();
        return Response.created(location).entity(saved).build();
    }

    /** {@code GET /api/v1/rooms/{roomId}} &mdash; single room lookup. */
    @GET
    @Path("/{roomId}")
    public Room getRoom(@PathParam("roomId") String roomId) {
        return roomRepo.findById(roomId)
                .orElseThrow(() -> new NotFoundException("No room registered under id '" + roomId + "'"));
    }

    /**
     * {@code DELETE /api/v1/rooms/{roomId}} &mdash; remove a room.
     * <p>
     * The operation is rejected with a 409 Conflict (via
     * {@link RoomNotEmptyException}) if any sensor is still bound to the room
     * because allowing the delete would orphan those sensors.
     */
    @DELETE
    @Path("/{roomId}")
    public Response deleteRoom(@PathParam("roomId") String roomId) {
        Room target = roomRepo.findById(roomId)
                .orElseThrow(() -> new NotFoundException("No room registered under id '" + roomId + "'"));

        if (target.getSensorIds() != null && !target.getSensorIds().isEmpty()) {
            throw new RoomNotEmptyException(
                    "Room '" + roomId + "' still has " + target.getSensorIds().size()
                            + " sensor(s) attached and cannot be removed.");
        }

        roomRepo.remove(roomId);
        return Response.noContent().build();
    }
}

package uk.ac.westminster.campus.repo;

import uk.ac.westminster.campus.domain.Room;

import java.util.Collection;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * In-memory store for {@link Room} entities.
 * <p>
 * The repository is exposed as an eager singleton because JAX-RS instantiates
 * resource classes per request; if state were kept on the resource itself,
 * everything would be wiped between calls. A {@link ConcurrentHashMap} keeps
 * the implementation thread-safe without any explicit synchronisation blocks.
 */
public final class RoomRepository {

    private static final RoomRepository INSTANCE = new RoomRepository();

    private final ConcurrentMap<String, Room> rooms = new ConcurrentHashMap<>();

    private RoomRepository() {
        // singleton
    }

    public static RoomRepository get() {
        return INSTANCE;
    }

    public Collection<Room> findAll() {
        return rooms.values();
    }

    public Optional<Room> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(rooms.get(id));
    }

    public boolean exists(String id) {
        return id != null && rooms.containsKey(id);
    }

    public Room save(Room room) {
        rooms.put(room.getId(), room);
        return room;
    }

    public boolean remove(String id) {
        return rooms.remove(id) != null;
    }
}

package uk.ac.westminster.campus.repo;

import uk.ac.westminster.campus.domain.Sensor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * In-memory store for {@link Sensor} entities. Uses a concurrent map so that
 * concurrent JAX-RS request threads can read/write safely without locks.
 */
public final class SensorRepository {

    private static final SensorRepository INSTANCE = new SensorRepository();

    private final ConcurrentMap<String, Sensor> sensors = new ConcurrentHashMap<>();

    private SensorRepository() {
    }

    public static SensorRepository get() {
        return INSTANCE;
    }

    public Collection<Sensor> findAll() {
        return sensors.values();
    }

    /**
     * Returns sensors matching the supplied {@code type} (case-insensitive).
     * If {@code type} is {@code null} or blank the entire collection is
     * returned, mirroring the optional-query-parameter contract.
     */
    public List<Sensor> findByType(String type) {
        if (type == null || type.isBlank()) {
            return new ArrayList<>(sensors.values());
        }
        final List<Sensor> matches = new ArrayList<>();
        for (Sensor s : sensors.values()) {
            if (type.equalsIgnoreCase(s.getType())) {
                matches.add(s);
            }
        }
        return matches;
    }

    public Optional<Sensor> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(sensors.get(id));
    }

    public boolean exists(String id) {
        return id != null && sensors.containsKey(id);
    }

    public Sensor save(Sensor sensor) {
        sensors.put(sensor.getId(), sensor);
        return sensor;
    }

    public boolean remove(String id) {
        return sensors.remove(id) != null;
    }
}

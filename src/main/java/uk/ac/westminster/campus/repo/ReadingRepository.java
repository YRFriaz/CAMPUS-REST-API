package uk.ac.westminster.campus.repo;

import uk.ac.westminster.campus.domain.SensorReading;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Holds historical {@link SensorReading} entries keyed by sensor identifier.
 * <p>
 * A {@link CopyOnWriteArrayList} is used per sensor because reads massively
 * outnumber writes for time-series-like data; this gives lock-free iteration
 * during {@code GET} requests.
 */
public final class ReadingRepository {

    private static final ReadingRepository INSTANCE = new ReadingRepository();

    private final ConcurrentMap<String, List<SensorReading>> bySensor = new ConcurrentHashMap<>();

    private ReadingRepository() {
    }

    public static ReadingRepository get() {
        return INSTANCE;
    }

    public List<SensorReading> historyFor(String sensorId) {
        final List<SensorReading> list = bySensor.get(sensorId);
        return (list == null) ? Collections.emptyList() : new ArrayList<>(list);
    }

    public void append(String sensorId, SensorReading reading) {
        bySensor.computeIfAbsent(sensorId, key -> new CopyOnWriteArrayList<>()).add(reading);
    }

    public void clearFor(String sensorId) {
        bySensor.remove(sensorId);
    }
}

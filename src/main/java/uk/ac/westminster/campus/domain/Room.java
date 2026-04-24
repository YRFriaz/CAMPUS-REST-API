package uk.ac.westminster.campus.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * POJO representation of a physical room on campus.
 * Sensors are tracked through their identifiers (a soft foreign key) so that
 * a Room object stays lightweight when serialised over the wire.
 */
public class Room {

    private String id;
    private String name;
    private int capacity;
    private List<String> sensorIds;

    public Room() {
        this.sensorIds = new ArrayList<>();
    }

    public Room(String id, String name, int capacity) {
        this();
        this.id = id;
        this.name = name;
        this.capacity = capacity;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public List<String> getSensorIds() {
        return sensorIds;
    }

    public void setSensorIds(List<String> sensorIds) {
        this.sensorIds = (sensorIds == null) ? new ArrayList<>() : sensorIds;
    }
}

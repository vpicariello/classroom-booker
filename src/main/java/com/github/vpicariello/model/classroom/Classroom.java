/**
 * @file Classroom.java
 * @brief Domain entity representing a bookable university classroom (ED1.1).
 */
package com.github.vpicariello.model.classroom;

import java.util.Locale;

/**
 * Represents a classroom of the university department (ED1.1).
 * <p>
 * A classroom is uniquely identified by its code (`id`, immutable after creation, FI1.6)
 * and stores name, building, floor, seat capacity and a logical-deletion flag used to
 * preserve historical data on past bookings (FI4.11).
 * <p>
 * Natural ordering is by classroom code (`id`), case-insensitive (FI1.10, FI1.2).
 *
 * @invariant `id != null && !id.isEmpty() && name != null && !name.isEmpty()`
 *            `&& building != null && capacity > 0`.
 *
 * @see Building
 * @see ClassroomRegistry
 */
public class Classroom implements Comparable<Classroom> {

    /** Unique classroom code (immutable key). */
    private final String id;

    /** Classroom display name. */
    private String name;

    /** Campus building where the classroom is located. */
    private Building building;

    /** Floor number inside the building. */
    private int floor;

    /** Maximum number of seats (strictly positive). */
    private int capacity;

    /** Logical deletion flag (`true` if kept only for past bookings history). */
    private boolean deleted;

    /**
     * Creates a new classroom.
     *
     * @param id       Unique classroom code (FI1.3).
     * @param name     Classroom name.
     * @param building Campus building.
     * @param floor    Floor number.
     * @param capacity Maximum seat capacity ({@code > 0}, FI1.4).
     * @param deleted  Logical deletion flag ({@code true} if kept only for past bookings history).
     *
     * @pre `id` and `name` are non-null and non-blank, `id` matches the admitted code format (FI1.3),
     *      `building != null` and `capacity > 0` (FI1.4).
     *
     * @throws IllegalArgumentException If `id` format is invalid (FI1.3), `name` is blank,
     *                                  `building` is `null` or `capacity <= 0` (FI1.4).
     */
    public Classroom(String id, String name, Building building, int floor, int capacity, boolean deleted) {
        if (id == null || !id.matches("[A-Za-z0-9-]{1,20}")) {
            throw new IllegalArgumentException("Invalid classroom id: " + id);
        }
        this.id = id;
        setName(name);
        setBuilding(building);
        setFloor(floor);
        setCapacity(capacity);
        this.deleted = deleted;
    }


    /**
     * Creates a new active classroom.
     *
     * @param id       Unique classroom code (FI1.3).
     * @param name     Classroom name.
     * @param building Campus building.
     * @param floor    Floor number.
     * @param capacity Maximum seat capacity ({@code > 0}, FI1.4).
     *
     * @pre `id` and `name` are non-null and non-blank, `id` matches the admitted code format (FI1.3),
     *      `building != null` and `capacity > 0` (FI1.4).
     *
     * @throws IllegalArgumentException If `id` format is invalid (FI1.3), `name` is blank,
     *                                  `building` is `null` or `capacity <= 0` (FI1.4).
     */
    public Classroom(String id, String name, Building building, int floor, int capacity) {
        this(id, name, building, floor, capacity, false);
    }

    /**
     * Returns the unique classroom code.
     * @return The classroom `id`.
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the classroom name.
     * @return The classroom `name`.
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the building where the classroom is located.
     * @return The `Building` enum value.
     */
    public Building getBuilding() {
        return building;
    }

    /**
     * Returns the floor number of the classroom.
     * @return The floor number.
     */
    public int getFloor() {
        return floor;
    }

    /**
     * Returns the seat capacity of the classroom.
     * @return The capacity (`> 0`).
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Indicates whether the classroom has been logically deleted.
     * @return `true` if logically deleted (historical record only), `false` if active.
     */
    public boolean isDeleted() {
        return deleted;
    }

    /**
     * Updates the classroom name (FI1.5).
     *
     * @param name New classroom name.
     * @pre `name != null` and not blank.
     * @post `getName()` reflects the updated name.
     * @throws IllegalArgumentException If `name` is `null` or blank.
     */
    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Classroom name cannot be null or blank");
        }
        this.name = name;
    }

    /**
     * Updates the classroom building (FI1.5).
     *
     * @param building New `Building` value.
     * @pre `building != null`.
     * @post `getBuilding()` returns `building`.
     * @throws IllegalArgumentException If `building` is `null`.
     */
    public void setBuilding(Building building) {
        if (building == null) {
            throw new IllegalArgumentException("Building cannot be null");
        }
        this.building = building;
    }

    /**
     * Updates the floor number of the classroom (FI1.5).
     *
     * @param floor New floor number.
     * @post `getFloor()` returns `floor`.
     */
    public void setFloor(int floor) {
        this.floor = floor;
    }

    /**
     * Updates the classroom seat capacity (FI1.4, FI1.5).
     *
     * @param capacity New seat capacity (`> 0`).
     * @pre `capacity > 0`.
     * @post `getCapacity()` returns `capacity`.
     * @throws IllegalArgumentException If `capacity <= 0`.
     */
    public void setCapacity(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than zero: " + capacity);
        }
        this.capacity = capacity;
    }

    /**
     * Marks the classroom as logically deleted.
     *
     * @note Package-private: intended to be called only by `ClassroomRegistry` (FI4.11).
     * @post `isDeleted()` returns `true`.
     * @see ClassroomRegistry
     */
    void markDeleted() {
        this.deleted = true;
    }

    /**
     * Clears the logical-deletion flag from the classroom.
     *
     * @note Package-private: intended to be called only by `ClassroomRegistry` when restoring.
     * @post `isDeleted()` returns `false`.
     * @see ClassroomRegistry
     */
    void unmarkDeleted() {
        this.deleted = false;
    }

    /**
     * Compares this classroom to another by code (`id`), case-insensitive (FI1.10).
     *
     * @param o Classroom to compare against.
     * @return Negative, zero or positive if this classroom precedes, equals or follows `o`.
     * @throws NullPointerException If `o` is `null`.
     */
    @Override
    public int compareTo(Classroom o) {
        if (o == null) {
            throw new NullPointerException("other Classroom cannot be null");
        }
        return this.id.compareToIgnoreCase(o.id);
    }

    /**
     * Checks equality by classroom code (`id`), ignoring case (FI1.2).
     *
     * @param o Object to compare.
     * @return `true` if `o` is a `Classroom` with the same `id` (case-insensitive), `false` otherwise.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (!(o instanceof Classroom))
            return false;
        Classroom other = (Classroom) o;
        return this.id.equalsIgnoreCase(other.id);    }

    /**
     * Computes a hash code from `id` (case-insensitive), consistent with `equals(Object)`.
     * @return Hash code for this classroom.
     */
    @Override
    public int hashCode() {
        return this.id.toLowerCase(Locale.ROOT).hashCode();
    }
}
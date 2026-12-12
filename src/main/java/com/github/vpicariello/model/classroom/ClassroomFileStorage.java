package com.github.vpicariello.model.classroom;

import com.github.vpicariello.model.stream.BookerInputStream;
import com.github.vpicariello.model.stream.BookerOutputStream;
import com.github.vpicariello.persistence.PersistentFileStorage;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashSet;
import java.util.Set;

/**
 * Handles the serialization of data stored inside a {@link ClassroomRegistry}.
 *
 * @author Vincenzo
 */
public class ClassroomFileStorage extends PersistentFileStorage {

    /**
     * The registry that holds the data to serialize.
     */
    private final ClassroomRegistry registry;

    /**
     * Creates a new {@link ClassroomFileStorage}.
     *
     * @param registry the registry whose data is serialized.
     * @param file     the file to save to.
     * @pre file != null
     */
    public ClassroomFileStorage(@NotNull ClassroomRegistry registry, @NotNull File file) {
        super(file);
        this.registry = registry;
    }

    @Override
    protected void loadData(@NotNull InputStream stream) throws IOException {
        BookerInputStream in = new BookerInputStream(stream);
        int amount = in.readInt();
        Set<Classroom> classrooms = new HashSet<>();

        if (amount < 0) {
            throw new IOException("Invalid classroom amount: " + amount);
        }

        for (int i = 0; i < amount; i++) {
            String id = in.readUTF();
            String name = in.readUTF();
            Building building = in.readEnum(Building.class);
            int floor = in.readInt();
            int capacity = in.readInt();
            boolean deleted = in.readBoolean();

            Classroom classroom;
            try {
                classroom = new Classroom(id, name, building, floor, capacity, deleted);
            } catch (IllegalArgumentException e) {
                throw new IOException("Invalid classroom data.", e);
            }

            if (!classrooms.add(classroom)) {
                throw new IOException("Duplicate classroom id found: " + classroom.getId());
            }
        }

        // Put in registry
        registry.clearClassrooms();
        for (Classroom classroom : classrooms) {
            registry.addClassroom(classroom);
        }
    }

    @Override
    protected void saveData(@NotNull OutputStream stream) throws IOException {
        BookerOutputStream out = new BookerOutputStream(stream);

        int amount = registry.getAllClassrooms().size();
        out.writeInt(amount);

        for (Classroom value : registry.getAllClassrooms()) {
            out.writeUTF(value.getId());
            out.writeUTF(value.getName());
            out.writeEnum(value.getBuilding());
            out.writeInt(value.getFloor());
            out.writeInt(value.getCapacity());
            out.writeBoolean(value.isDeleted());
        }
    }
}

package com.github.vpicariello.model.classroom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.*;

public class ClassroomFileStorageTest {

    @TempDir
    Path dir;

    ClassroomRegistry registry;
    ClassroomFileStorage storage;

    @BeforeEach
    public void beforeEach() {
        File file = dir.resolve("classrooms.bin").toFile();

        registry = new ClassroomRegistry();
        storage = new ClassroomFileStorage(registry, file);
    }

    @Test
    public void testSameClassroomsBeforeAndAfterSaveLoad() throws IOException {
        Classroom[] classrooms = {
                new Classroom("room01", "Room", Building.A, 0, 50, true),
                new Classroom("room02", "Room", Building.D, 1, 100),
                new Classroom("room03", "Room", Building.F, 0, 50),
                new Classroom("room04", "Room", Building.E, 2, 150, true),
                new Classroom("room05", "Room", Building.A, -1, 200),
        };

        for (Classroom classroom : classrooms) {
            registry.addClassroom(classroom);
        }

        // Serialize, clear and load
        storage.save();
        registry.clearClassrooms();
        storage.load();

        // Check if storage state is unchanged
        assertEquals(3, registry.getActiveClassrooms().size());
        assertEquals(5, registry.getAllClassrooms().size());

        assertTrue(registry.getAllClassrooms().containsAll(Arrays.asList(classrooms)));

        Iterator<Classroom> iterator = registry.getActiveClassrooms().iterator();
        assertEquals(classrooms[1], iterator.next());
        assertEquals(classrooms[2], iterator.next());
        assertEquals(classrooms[4], iterator.next());
    }

    @Test
    public void testSaveAndLoadEmptyRegistry() throws IOException {
        storage.save();
        registry.clearClassrooms();
        storage.load();

        assertTrue(registry.getAllClassrooms().isEmpty());
        assertTrue(registry.getActiveClassrooms().isEmpty());
    }

    @Test
    public void testOverwriteExistingFile() throws IOException {
        registry.addClassroom(new Classroom("room01", "Room", Building.A, 0, 50));
        registry.addClassroom(new Classroom("room02", "Room", Building.B, 1, 80));
        storage.save();

        registry.clearClassrooms();
        registry.addClassroom(new Classroom("room03", "Lab", Building.C, 2, 30, true));
        storage.save();

        registry.clearClassrooms();
        storage.load();

        assertEquals(1, registry.getAllClassrooms().size());
        assertTrue(registry.getAllClassrooms().contains(
                new Classroom("room03", "Lab", Building.C, 2, 30, true)
        ));
    }

    @Test
    public void testLoadNonExistentFile() {
        File missingFile = dir.resolve("missing.bin").toFile();
        ClassroomFileStorage missingStorage = new ClassroomFileStorage(registry, missingFile);

        assertThrows(FileNotFoundException.class, missingStorage::load);
    }

    @Test
    public void testLoadCorruptedFile() throws IOException {
        File badFile = dir.resolve("corrupt.bin").toFile();
        Files.write(badFile.toPath(), "not-valid-binary-data".getBytes(StandardCharsets.UTF_8));
        ClassroomFileStorage badStorage = new ClassroomFileStorage(registry, badFile);

        assertThrows(IOException.class, badStorage::load);
    }

    @Test
    public void testPreservesAllClassroomFields() throws IOException {
        Classroom expected = new Classroom("lab-b1", "Physics Lab", Building.D, -1, 120, true);
        registry.addClassroom(expected);

        storage.save();
        registry.clearClassrooms();
        storage.load();

        Classroom loaded = registry.getAllClassrooms().iterator().next();
        assertEquals(expected.getId(), loaded.getId());
        assertEquals(expected.getName(), loaded.getName());
        assertEquals(expected.getBuilding(), loaded.getBuilding());
        assertEquals(expected.getFloor(), loaded.getFloor());
        assertEquals(expected.getCapacity(), loaded.getCapacity());
        assertEquals(expected.isDeleted(), loaded.isDeleted());
    }
}

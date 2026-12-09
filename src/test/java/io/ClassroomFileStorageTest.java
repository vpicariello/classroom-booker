package io;

import com.github.vpicariello.model.classroom.Building;
import com.github.vpicariello.model.classroom.Classroom;
import com.github.vpicariello.model.classroom.ClassroomFileStorage;
import com.github.vpicariello.model.classroom.ClassroomRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ClassroomFileStorageTest {

    @TempDir
    Path dir;

    ClassroomRegistry registry;
    ClassroomFileStorage storage;

    @BeforeEach
    public void beforeEach() {
        File file = dir.resolve("professors.bin").toFile();

        registry = new ClassroomRegistry();
        storage = new ClassroomFileStorage(registry, file);
    }

    @Test
    public void test() throws IOException {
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
}

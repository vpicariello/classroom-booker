package io;

import com.github.vpicariello.model.professor.Professor;
import com.github.vpicariello.model.professor.ProfessorFileStorage;
import com.github.vpicariello.model.professor.ProfessorRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.*;

public class TestProfessorFileStorage {

    @TempDir
    Path dir;

    ProfessorRegistry registry;
    ProfessorFileStorage storage;

    @BeforeEach
    public void beforeEach() {
        File file = dir.resolve("professors.bin").toFile();

        registry = new ProfessorRegistry();
        storage = new ProfessorFileStorage(registry, file);
    }

    @Test
    public void test() throws IOException {
        Professor[] professors = {
                new Professor("j.doe@unisa.it", "John", "Doe", true),
                new Professor("j.doe1@unisa.it", "Jane", "Doe"),
                new Professor("j.doe2@unisa.it", "Jonnie", "Doe"),
                new Professor("r.doe@unisa.it", "Richard", "Doe", true),
                new Professor("j.smith@unisa.it", "John", "Smith")
        };

        for (Professor professor : professors) {
            registry.addProfessor(professor);
        }

        // Serialize, clear and load
        storage.save();
        registry.clearProfessors();
        storage.load();

        // Check if storage state is unchanged
        assertEquals(3, registry.getActiveProfessors().size());
        assertEquals(5, registry.getAllProfessors().size());

        assertTrue(registry.getAllProfessors().containsAll(Arrays.asList(professors)));

        Iterator<Professor> iterator = registry.getActiveProfessors().iterator();
        assertEquals(professors[1], iterator.next());
        assertEquals(professors[2], iterator.next());
        assertEquals(professors[4], iterator.next());
    }
}

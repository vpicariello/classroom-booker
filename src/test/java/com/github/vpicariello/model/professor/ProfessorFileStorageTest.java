package com.github.vpicariello.model.professor;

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

public class ProfessorFileStorageTest {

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

    @Test
    public void testSaveAndLoadEmptyRegistry() throws IOException {
        storage.save();
        registry.clearProfessors();
        storage.load();

        assertTrue(registry.getAllProfessors().isEmpty());
        assertTrue(registry.getActiveProfessors().isEmpty());
    }

    @Test
    public void testOverwriteExistingFile() throws IOException {
        registry.addProfessor(new Professor("a.rossi@unisa.it", "Mario", "Rossi"));
        registry.addProfessor(new Professor("l.bianchi@unisa.it", "Laura", "Bianchi"));
        storage.save();

        registry.clearProfessors();
        registry.addProfessor(new Professor("m.verdi@unisa.it", "Marco", "Verdi", true));
        storage.save();

        registry.clearProfessors();
        storage.load();

        assertEquals(1, registry.getAllProfessors().size());
        assertTrue(registry.getAllProfessors().contains(
                new Professor("m.verdi@unisa.it", "Marco", "Verdi", true)
        ));
    }

    @Test
    public void testLoadNonExistentFile() {
        File missingFile = dir.resolve("missing.bin").toFile();
        ProfessorFileStorage missingStorage = new ProfessorFileStorage(registry, missingFile);

        assertThrows(FileNotFoundException.class, missingStorage::load);
    }

    @Test
    public void testLoadCorruptedFile() throws IOException {
        File badFile = dir.resolve("corrupt.bin").toFile();
        Files.write(badFile.toPath(), "not-valid-binary-data".getBytes(StandardCharsets.UTF_8));
        ProfessorFileStorage badStorage = new ProfessorFileStorage(registry, badFile);

        assertThrows(IOException.class, badStorage::load);
    }

    @Test
    public void testPreservesAllProfessorFields() throws IOException {
        Professor expected = new Professor("e.fermi@unisa.it", "Enrico", "Fermi", true);
        registry.addProfessor(expected);

        storage.save();
        registry.clearProfessors();
        storage.load();

        Professor loaded = registry.getAllProfessors().iterator().next();
        assertEquals(expected.getEmail(), loaded.getEmail());
        assertEquals(expected.getName(), loaded.getName());
        assertEquals(expected.getSurname(), loaded.getSurname());
        assertEquals(expected.isDeleted(), loaded.isDeleted());
    }
}
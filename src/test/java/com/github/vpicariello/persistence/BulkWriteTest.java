package com.github.vpicariello.persistence;

import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class BulkWriteTest {

    @TempDir
    Path tempDir;

    @Test
    void writesAllStoragesAndCleansUpTempFiles() throws IOException {
        Path existingTarget = tempDir.resolve("nested/config.txt");
        Files.createDirectories(existingTarget.getParent());
        Files.write(existingTarget, "old-config".getBytes(StandardCharsets.UTF_8));

        Path newTarget = tempDir.resolve("nested/data.bin");

        PersistentFileStorage s1 = storageOf(existingTarget, out ->
                out.write("new-config".getBytes(StandardCharsets.UTF_8)));

        PersistentFileStorage s2 = storageOf(newTarget, out ->
                out.write("new-data".getBytes(StandardCharsets.UTF_8)));

        BulkWrite bulkWrite = new BulkWrite(Arrays.asList(s1, s2));
        bulkWrite.execute();

        assertEquals("new-config", readUtf8(existingTarget));
        assertEquals("new-data", readUtf8(newTarget));
        assertNoLeftoverArtifacts(existingTarget.getParent());
    }

    @Test
    void rollsBackStagingWhenLaterStorageThrowsIOException() throws IOException {
        Path firstTarget = tempDir.resolve("first.txt");
        Files.write(firstTarget, "original-first".getBytes(StandardCharsets.UTF_8));

        Path secondTarget = tempDir.resolve("second.txt");

        PersistentFileStorage s1 = storageOf(firstTarget, out -> {
            out.write("partial-first-".getBytes(StandardCharsets.UTF_8));
            out.flush();
        });
        PersistentFileStorage s2 = storageOf(secondTarget, out -> {
            out.write("partial-second".getBytes(StandardCharsets.UTF_8));
            throw new IOException("disk full");
        });

        BulkWrite bulkWrite = new BulkWrite(Arrays.asList(s1, s2));

        assertThrows(IOException.class, bulkWrite::execute);
        assertEquals("original-first", readUtf8(firstTarget));
        assertFalse(Files.exists(secondTarget));
        assertNoLeftoverArtifacts(tempDir);
    }
    @Test
    void rollsBackCommittedFilesWhenTargetIsNonEmptyDirectory() throws IOException {
        Path firstTarget = tempDir.resolve("first.txt");
        Files.write(firstTarget, "original-first".getBytes(StandardCharsets.UTF_8));

        Path secondTargetDir = tempDir.resolve("second-as-dir");
        Files.createDirectories(secondTargetDir.resolve("child.txt"));

        PersistentFileStorage s1 = storageOf(firstTarget, out ->
                out.write("updated-first".getBytes(StandardCharsets.UTF_8)));
        PersistentFileStorage s2 = storageOf(secondTargetDir, out ->
                out.write("data".getBytes(StandardCharsets.UTF_8)));

        BulkWrite bulkWrite = new BulkWrite(Arrays.asList(s1, s2));

        assertThrows(IOException.class, bulkWrite::execute);
        assertTrue(Files.exists(firstTarget));
        assertEquals("original-first", readUtf8(firstTarget));
        assertNoLeftoverArtifacts(tempDir);
    }

    @Test
    void handlesEmptyStorageList() throws IOException {
        BulkWrite bulkWrite = new BulkWrite(Collections.emptyList());
        bulkWrite.execute();
        assertNoLeftoverArtifacts(tempDir);
    }

    private PersistentFileStorage storageOf(Path target, ThrowingConsumer<OutputStream> writer) {
        return new PersistentFileStorage(target.toFile()) {
            @Override
            protected void loadData(@NotNull InputStream in) throws IOException {

            }

            @Override
            protected void saveData(@NotNull OutputStream out) throws IOException {
                writer.accept(out);
            }
        };
    }

    private String readUtf8(Path path) throws IOException {
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private void assertNoLeftoverArtifacts(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            boolean hasTempOrBackup = walk
                    .filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .anyMatch(name -> name.startsWith("bulk-write-") || name.startsWith("bulk-backup-"));

            assertFalse(hasTempOrBackup, "Expected no leftover .tmp or .bak files in " + dir);
        }
    }

    @FunctionalInterface
    private interface ThrowingConsumer<T> {
        void accept(T t) throws IOException;
    }
}
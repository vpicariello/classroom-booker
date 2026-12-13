package com.github.vpicariello.persistence;

import org.jetbrains.annotations.NotNull;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;

/**
 * Represents a bulk write operation using {@link PersistentFileStorage}s.
 * <p>
 * Allows to save multiple data types handled by different {@link PersistentFileStorage},
 * ensuring that either every write happens or none happen in case of an {@link java.io.IOException}.
 * This is done through the creation of temporary files that are atomically moved into place and cleaned up once done.
 */
class BulkWrite {

    private final Collection<PersistentFileStorage> storages;

    BulkWrite(@NotNull Collection<PersistentFileStorage> storages) {
        this.storages = storages;
    }

    void execute() throws IOException {
        Map<PersistentFileStorage, Path> tempFiles = new LinkedHashMap<>();

        // Phase 1: Write all data to temporary files first.
        try {
            for (PersistentFileStorage storage : storages) {
                Path target = storage.getFile().toPath();
                Path parentDir = target.toAbsolutePath().getParent();

                Files.createDirectories(parentDir);
                Path tempFile = Files.createTempFile(parentDir, "bulk-write-", ".tmp");
                tempFiles.put(storage, tempFile);

                try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(tempFile))) {
                    storage.saveData(out);
                }
            }
        } catch (IOException e) {
            deleteQuietly(tempFiles.values());
            throw e;
        }

        // Phase 2: Commit staged files with backup/rollback support.
        List<CommittedEntry> committed = new ArrayList<>();
        try {
            for (Map.Entry<PersistentFileStorage, Path> entry : tempFiles.entrySet()) {
                Path target = entry.getKey().getFile().toPath();
                Path tempFile = entry.getValue();
                Path backupFile = null;

                if (Files.exists(target)) {
                    if (Files.isDirectory(target)) {
                        throw new IOException("Target path is a directory, expected a file: " + target);
                    }

                    Path backupDir = target.toAbsolutePath().getParent();
                    backupFile = Files.createTempFile(backupDir, "bulk-backup-", ".bak");
                    Files.move(target, backupFile, StandardCopyOption.REPLACE_EXISTING);
                }

                committed.add(new CommittedEntry(target, backupFile));
                Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING);
            }

            // Clean up backups once all targets are updated.
            for (CommittedEntry entry : committed) {
                if (entry.backupFile != null) {
                    Files.deleteIfExists(entry.backupFile);
                }
            }
        } catch (IOException e) {
            rollback(committed);
            deleteQuietly(tempFiles.values());
            throw e;
        }
    }

    private void rollback(List<CommittedEntry> committed) {
        for (int i = committed.size() - 1; i >= 0; i--) {
            CommittedEntry entry = committed.get(i);
            try {
                Files.deleteIfExists(entry.target);

                if (entry.backupFile != null && Files.exists(entry.backupFile)) {
                    Files.move(entry.backupFile, entry.target, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ignored) {
                // Best-effort rollback; preserve original failure cause.
            }
        }
    }

    private void deleteQuietly(Iterable<Path> paths) {
        for (Path path : paths) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException ignored) {
                // Best-effort cleanup. Don't report exceptions
            }
        }
    }

    private static final class CommittedEntry {
        private final Path target;
        private final Path backupFile;

        private CommittedEntry(Path target, Path backupFile) {
            this.target = target;
            this.backupFile = backupFile;
        }
    }
}
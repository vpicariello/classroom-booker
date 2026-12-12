package com.github.vpicariello.model.professor;

import com.github.vpicariello.model.stream.BookerInputStream;
import com.github.vpicariello.model.stream.BookerOutputStream;
import com.github.vpicariello.persistence.PersistentFileStorage;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Handles the serialization of data stored inside a {@link ProfessorRegistry}.
 *
 * @author Vincenzo
 */
public class ProfessorFileStorage extends PersistentFileStorage {

    /**
     * The registry that holds the data to serialize
     */
    private final ProfessorRegistry registry;

    /**
     * Creates a new {@link ProfessorFileStorage}.
     *
     * @param registry the registry whose data is serialized.
     * @param file     the file to save to.
     * @pre file != null
     */
    public ProfessorFileStorage(@NotNull ProfessorRegistry registry, @NotNull File file) {
        super(file);
        this.registry = registry;
    }

    @Override
    protected void loadData(@NotNull InputStream stream) throws IOException {
        BookerInputStream in = new BookerInputStream(stream);
        int amount = in.readInt();
        Set<Professor> professors = new HashSet<>();

        if (amount < 0) {
            throw new IOException("Invalid professor amount: " + amount);
        }

        for (int i = 0; i < amount; i++) {
            String email = in.readUTF();
            String name = in.readUTF();
            String surname = in.readUTF();
            boolean deleted = in.readBoolean();

            Professor professor;
            try {
                professor = new Professor(email, name, surname, deleted);
            } catch (IllegalArgumentException e) {
                throw new IOException("Invalid professor data.", e);
            }

            if (!professors.add(professor)) {
                throw new IOException("Duplicate professor email: " + professor.getEmail());
            }
        }

        // Put in registry
        registry.clearProfessors();
        for (Professor professor : professors) {
            registry.addProfessor(professor);
        }
    }

    @Override
    protected void saveData(@NotNull OutputStream stream) throws IOException {
        BookerOutputStream out = new BookerOutputStream(stream);

        Collection<Professor> professors = registry.getAllProfessors();
        int amount = professors.size();
        out.writeInt(amount);

        for (Professor value : professors) {
            out.writeUTF(value.getEmail());
            out.writeUTF(value.getName());
            out.writeUTF(value.getSurname());
            out.writeBoolean(value.isDeleted());
        }
    }
}

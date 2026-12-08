package com.github.vpicariello.model.professor;

import com.github.vpicariello.model.filter.Filter;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * @author Flavia
 * @brief Registry managing active and logically deleted professors (ED1.2,
 * FI4.11).
 * <p>
 * Indexes all professors by case-insensitive email (FI2.2) and maintains active
 * professors sorted by surname and name, with email as tie-breaker (FI2.9).
 * @par Invariant
 * Every entry in `professorMap` is keyed by its normalized
 * lowercase email (FI2.2); `activeProfessors` contains all and only non-deleted
 * professors in `professorMap`, sorted by surname and name (FI2.9).
 * @see Professor
 * @see Filter
 */
public class ProfessorRegistry {

    /**
     * @brief Map of all professors (active and deleted) keyed by normalized
     * lowercase email.
     */
    private final Map<String, Professor> professorMap;

    /**
     * @brief Sorted set of active professors ordered by surname and name, with
     * email as tie-breaker.
     */
    private final SortedSet<Professor> activeProfessors;

    /**
     * @brief Creates an empty professor registry.
     * @post Both `professorMap` and `activeProfessors` are empty.
     */
    public ProfessorRegistry() {
        this.professorMap = new HashMap<>();
        this.activeProfessors = new TreeSet<>();
    }

    /**
     * @param input  Search text.
     * @param filter Optional extra filter (may be `null`).
     * @return Iterator over matching active professors sorted by surname and
     * name.
     * @brief Returns an iterator over active professors matching the search
     * text and optional filter (FI2.10, FI2.11, FI2.12).
     * <p>
     * Matches words as case-insensitive prefixes of name/surname in any order
     * (FI2.10) or as case-insensitive substrings of the email (FI2.11).
     * @pre `input != null`.
     * @post The registry state is unchanged.
     */
    public Iterator<Professor> allMatching(String input, Filter<Professor> filter) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @param professor Professor to register.
     * @throws IllegalStateException If a professor with the same email
     *                               (case-insensitive) is already registered (FI2.2).
     * @brief Registers a new professor using case-insensitive email uniqueness
     * (FI2.1, FI2.2).
     * @pre `professor != null`.
     * @post `professor` is stored in `professorMap` and, if active, in
     * `activeProfessors`.
     */
    public void addProfessor(Professor professor) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @param email   Professor's email (case-insensitive).
     * @param name    New first name.
     * @param surname New last name.
     * @throws IllegalArgumentException If no active professor exists for
     *                                  `email` (FI2.5).
     * @brief Updates first name and last name of an active professor, keeping
     * sorting consistent (FI2.5, FI2.9).
     * @pre `email`, `name`, and `surname` are non-null and non-blank (UC7).
     * @post The professor's name and surname are updated and `activeProfessors`
     * remains sorted (FI2.9).
     */
    public void updateProfessor(String email, String name, String surname) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @param email     Professor's email (case-insensitive).
     * @param permanent `true` to remove permanently, `false` to mark as
     *                  logically deleted.
     * @return `true` if removed or marked deleted, `false` if not found (or
     * already logically deleted when `permanent` is `false`).
     * @brief Removes a professor either permanently or logically (FI2.7,
     * FI4.11).
     * @pre `email != null`.
     * @post If `permanent` is `true`, the professor is absent from both
     * `professorMap` and `activeProfessors`; if `false`, the professor remains
     * in `professorMap` with `isDeleted() == true` and is absent from
     * `activeProfessors` (FI4.11).
     */
    //todo: change to remove control coupling
    public boolean removeProfessor(String email, boolean permanent) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * Removes all of the professors present in the registry.
     *
     * @post the registry is empty
     */
    public void clearProfessors() {
        throw new UnsupportedOperationException("not yet implemented");
    }

    /**
     * @param email Professor's email (case-insensitive).
     * @return `true` if the professor was deleted and restored, `false` if
     * already active.
     * @throws IllegalArgumentException If no professor exists for `email`.
     * @brief Restores a logically deleted professor and re-inserts them into
     * `activeProfessors`.
     * @pre `email != null`.
     * @post The professor has `isDeleted() == false` and is present in
     * `activeProfessors`.
     */
    public boolean restoreProfessor(String email) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @param email        Professor's email.
     * @param allowDeleted `true` to include logically deleted professors,
     *                     `false` for active ones only.
     * @return Matching `Professor`, or `null` if not found (or deleted when
     * `allowDeleted` is `false`).
     * @brief Returns the professor associated with the given email
     * (case-insensitive).
     * @pre `email != null`.
     * @post The registry state is unchanged.
     */
    //todo: change to remove control coupling
    public Professor getProfessor(String email, boolean allowDeleted) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @return Unmodifiable sorted set of active professors.
     * @brief Returns an unmodifiable view of active professors sorted by
     * surname and name (FI2.9).
     * @post The registry state is unchanged and the returned set is non-null.
     */
    public SortedSet<Professor> getActiveProfessors() {
        return Collections.unmodifiableSortedSet(activeProfessors);
    }

    /**
     * @return Unmodifiable collection of all registered professors.
     * @brief Returns an unmodifiable view of all professors, including
     * logically deleted ones (FI4.3, FI4.11, FI5.2).
     * @post The registry state is unchanged and the returned collection is
     * non-null.
     */
    public Collection<Professor> getAllProfessors() {
        return Collections.unmodifiableCollection(professorMap.values());
    }
}

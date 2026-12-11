package com.github.vpicariello.model.professor;

import com.github.vpicariello.model.filter.Filter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * @brief Registry managing active and logically deleted professors (ED1.2,
 * FI4.11).
 *
 * Indexes all professors by case-insensitive email (FI2.2) and maintains active
 * professors sorted by surname and name, with email as tie-breaker (FI2.9).
 *
 * @par Invariant
 * Every entry in `professorMap` is keyed by its normalized
 * lowercase email (FI2.2); `activeProfessors` contains all and only non-deleted
 * professors in `professorMap`, sorted by surname and name (FI2.9).
 *
 * @author Flavia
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
     * @brief Returns an iterator over active professors matching the search
     * text and optional filter (FI2.10, FI2.11, FI2.12).
     *
     * Matches words as case-insensitive prefixes of name/surname in any order
     * (FI2.10) or as case-insensitive substrings of the email (FI2.11).
     *
     * @param input Search text.
     * @param filter Optional extra filter (may be `null`).
     * @pre `input != null`.
     * @post The registry state is unchanged.
     * @return Iterator over matching active professors sorted by surname and
     * name.
     */
    public Iterator<Professor> allMatching(String input, Filter<Professor> filter) {
        //Defensive fail-fast check for the @pre contract.
        if (input == null) {
            throw new IllegalArgumentException();
        }
        String query = input.trim().toLowerCase(Locale.ROOT);
        //ArrayList preserves activeProfessors order with less memory overhead and faster iteration than LinkedList.
        List<Professor> results = new ArrayList<>();
        for (Professor professor : activeProfessors) {
            //Blank query matches all active professors; otherwise match by name/surname prefixes (FI2.10) or email substring (FI2.11).
            boolean textOk = query.isEmpty() || matchesQuery(professor, query);
            //Optional extra filter: if omitted (null), every text-matching professor is accepted.
            boolean filterOk = (filter == null) || filter.matches(professor);
            if (textOk && filterOk) {
                results.add(professor);
            }
        }
        //Return a read-only iterator so callers cannot alter the results via remove().
        return Collections.unmodifiableList(results).iterator();
    }

    /**
     * @brief Registers a new professor using case-insensitive email uniqueness
     * (FI2.1, FI2.2).
     *
     * @param professor Professor to register.
     * @pre `professor != null`.
     * @post `professor` is stored in `professorMap` and, if active, in
     * `activeProfessors`.
     * @throws IllegalStateException If a professor with the same email
     * (case-insensitive) is already registered (FI2.2).
     */
    public void addProfessor(Professor professor) {
        if (professor == null) {
            throw new IllegalArgumentException();
        }
        String key = normalizeEmail(professor.getEmail());
        //By class invariant, activeProfessors is a subset of professorMap, so checking professorMap suffices (FI2.2, FI4.11).
        if (professorMap.containsKey(key)) {
            throw new IllegalStateException();
        }
        professorMap.put(key, professor);
        if (!professor.isDeleted()) {
            activeProfessors.add(professor);
        }
    }

    /**
     * @brief Updates first name and last name of an active professor, keeping
     * sorting consistent (FI2.5, FI2.9).
     *
     * @param email Professor's email (case-insensitive).
     * @param name New first name.
     * @param surname New last name.
     *
     * @pre `email`, `name`, and `surname` are non-null and non-blank (UC7).
     * @post The professor's name and surname are updated and `activeProfessors`
     * remains sorted (FI2.9).
     * @throws IllegalArgumentException If no active professor exists for
     * `email` (FI2.5).
     */
    public void updateProfessor(String email, String name, String surname) {
        if (email == null || name == null || name.trim().isEmpty() || surname == null || surname.trim().isEmpty()) {
            throw new IllegalArgumentException();
        }
        Professor professor = professorMap.get(normalizeEmail(email));
        if (professor == null || professor.isDeleted()) {
            throw new IllegalArgumentException();
        }
        activeProfessors.remove(professor);
        professor.setName(name);
        professor.setSurname(surname);
        activeProfessors.add(professor);
    }

    /**
     * @brief Removes a professor either permanently or logically (FI2.7,
     * FI4.11).
     *
     * @param email Professor's email (case-insensitive).
     * @param permanent `true` to remove permanently, `false` to mark as
     * logically deleted.
     * @pre `email != null`.
     * @post If `permanent` is `true`, the professor is absent from both
     * `professorMap` and `activeProfessors`; if `false`, the professor remains
     * in `professorMap` with `isDeleted() == true` and is absent from
     * `activeProfessors` (FI4.11).
     * @return `true` if removed or marked deleted, `false` if not found (or
     * already logically deleted when `permanent` is `false`).
     */
    //todo: change to remove control coupling
    public boolean removeProfessor(String email, boolean permanent) {
        if (email == null) {
            throw new IllegalArgumentException();
        }
        String key = normalizeEmail(email);
        Professor professor = professorMap.get(key);
        //Professor not found in the registry.
        if (professor == null) {
            return false;
        }
        //Permanent removal: delete from both map and active set (safe no-op if already logically deleted).
        if (permanent) {
            professorMap.remove(key);
            activeProfessors.remove(professor);
            return true;
        }
        //Logical deletion requested, but professor is already deleted.
        if (professor.isDeleted()) {
            return false;
        }
        //Logical deletion: remove from active set and keep historical record in map (FI4.11).
        activeProfessors.remove(professor);
        professor.markDeleted();
        return true;
    }

    /**
     * @brief Removes all of the professors present in the registry.
     *
     * @post the registry is empty.
     */
    public void clearProfessors() {
        //Clear both structures together to preserve the class invariant (e.g., before reloading from file).
        professorMap.clear();
        activeProfessors.clear();
    }

    /**
     * @brief Restores a logically deleted professor and re-inserts them into
     * `activeProfessors`.
     *
     * @param email Professor's email (case-insensitive).
     * @pre `email != null`.
     * @post The professor has `isDeleted() == false` and is present in
     * `activeProfessors`.
     * @return `true` if the professor was deleted and restored, `false` if
     * already active.
     * @throws IllegalArgumentException If no professor exists for `email`.
     */
    public boolean restoreProfessor(String email) {
        if (email == null) {
            throw new IllegalArgumentException();
        }
        Professor professor = professorMap.get(normalizeEmail(email));
        //Professor not found in the registry.
        if (professor == null) {
            throw new IllegalArgumentException();
        }
        //Professor is already active: nothing to restore.
        if (!professor.isDeleted()) {
            return false;
        }
        //Restore logically deleted professor and re-insert into active set.
        professor.unmarkDeleted();
        activeProfessors.add(professor);
        return true;
    }

    /**
     * @brief Returns the professor associated with the given email
     * (case-insensitive).
     *
     * @param email Professor's email.
     * @param allowDeleted `true` to include logically deleted professors,
     * `false` for active ones only.
     * @pre `email != null`.
     * @post The registry state is unchanged.
     * @return Matching `Professor`, or `null` if not found (or deleted when
     * `allowDeleted` is `false`).
     */
    //todo: change to remove control coupling
    public Professor getProfessor(String email, boolean allowDeleted) {
        if (email == null) {
            throw new IllegalArgumentException();
        }
        Professor professor = professorMap.get(normalizeEmail(email));
        //Professor not found in the registry.
        if (professor == null) {
            return null;
        }
        //Professor is logically deleted and caller requested active professors only.
        if (professor.isDeleted() && !allowDeleted) {
            return null;
        }
        return professor;
    }

    /**
     * @brief Returns an unmodifiable view of active professors sorted by
     * surname and name (FI2.9).
     *
     * @post The registry state is unchanged and the returned set is non-null.
     * @return Unmodifiable sorted set of active professors.
     */
    public SortedSet<Professor> getActiveProfessors() {
        return Collections.unmodifiableSortedSet(activeProfessors);
    }

    /**
     * @brief Returns an unmodifiable view of all professors, including
     * logically deleted ones (FI4.3, FI4.11, FI5.2).
     *
     * @post The registry state is unchanged and the returned collection is
     * non-null.
     * @return Unmodifiable collection of all registered professors.
     */
    public Collection<Professor> getAllProfessors() {
        return Collections.unmodifiableCollection(professorMap.values());
    }

    //Normalizes an email address (trim + lowercase) for case-insensitive map keys (FI2.2).
    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean matchesQuery(Professor professor, String query) {
        if (normalizeEmail(professor.getEmail()).contains(query)) {
            return true;
        }
        //Split query and full name on one or more spaces ("\\s+") to match prefixes in any order (FI2.10).
        String[] queryTokens = query.split("\\s+");
        String fullName = (professor.getName() + " " + professor.getSurname()).toLowerCase(Locale.ROOT);
        String[] nameTokens = fullName.split("\\s+");

        if (queryTokens.length > nameTokens.length) {
            return false;
        }
        return matchesDistinctTokens(queryTokens, 0, nameTokens, new boolean[nameTokens.length]);
    }

    //Recursively matches each query token as a prefix of a distinct name/surname word (FI2.10).
    private static boolean matchesDistinctTokens(String[] queryTokens, int queryIndex, String[] targetTokens, boolean[] used) {
        if (queryIndex == queryTokens.length) {
            return true;
        }
        String token = queryTokens[queryIndex];
        for (int i = 0; i < targetTokens.length; i++) {
            if (!used[i] && targetTokens[i].startsWith(token)) {
                used[i] = true;
                if (matchesDistinctTokens(queryTokens, queryIndex + 1, targetTokens, used)) {
                    return true;
                }
                used[i] = false;
            }
        }
        return false;
    }
}

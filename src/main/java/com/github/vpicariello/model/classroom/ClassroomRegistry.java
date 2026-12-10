package com.github.vpicariello.model.classroom;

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
 * @brief Registry managing active and logically deleted classrooms (ED1.1,
 * FI4.11).
 *
 * Indexes all classrooms by case-insensitive code (FI1.2) and maintains active
 * classrooms sorted by code (FI1.10).
 *
 * @par Invariant
 * Every entry in `classroomMap` is keyed by its normalized
 * lowercase code (FI1.2); `activeClassrooms` contains all and only non-deleted
 * classrooms in `classroomMap`, sorted by code (FI1.10).
 *
 * @author Flavia
 * @see Classroom
 * @see Filter
 */
public class ClassroomRegistry {

    /**
     * @brief Map of all classrooms (active and deleted) keyed by normalized
     * lowercase code.
     */
    private final Map<String, Classroom> classroomMap;

    /**
     * @brief Sorted set of active classrooms ordered by code (FI1.10).
     */
    private final SortedSet<Classroom> activeClassrooms;

    /**
     * @brief Creates an empty classroom registry.
     * @post Both `classroomMap` and `activeClassrooms` are empty.
     */
    public ClassroomRegistry() {
        this.classroomMap = new HashMap<>();
        this.activeClassrooms = new TreeSet<>();
    }

    /**
     * @brief Returns an iterator over active classrooms matching the search
     * text and optional filter (FI1.11-FI1.17, UC5).
     *
     * Matches `input` as a case-insensitive substring of either the classroom
     * code (FI1.12) or name (FI1.11); if `input` is `null` or blank, matches
     * all active classrooms accepted by `filter` (UC5).
     *
     * @param input Optional search text for code or name (may be `null` or
     * blank).
     * @param filter Optional extra filter, e.g., building or minimum capacity
     * (may be `null`).
     * @post The registry state is unchanged.
     * @return Iterator over matching active classrooms sorted by code.
     */
    public Iterator<Classroom> allMatching(String input, Filter<Classroom> filter) {
        //Optional search text: null or blank matches all active classrooms (UC5, FI1.13-FI1.17).
        String query = (input == null) ? "" : input.trim().toLowerCase(Locale.ROOT);
        //ArrayList preserves activeClassrooms order with less memory overhead and faster iteration than LinkedList.
        List<Classroom> results = new ArrayList<>();
        for (Classroom classroom : activeClassrooms) {
            //Blank query matches all active classrooms; otherwise match code (FI1.12) or name (FI1.11) substring.
            boolean textOk = query.isEmpty() || matchesQuery(classroom, query);
            //Optional extra filter (e.g., building or minimum capacity): if null, every text-matching classroom is accepted.
            boolean filterOk = (filter == null) || filter.matches(classroom);
            if (textOk && filterOk) {
                results.add(classroom);
            }
        }
        //Return a read-only iterator so callers cannot alter the results via remove().
        return Collections.unmodifiableList(results).iterator();
    }

    /**
     * @brief Registers a new classroom using case-insensitive code uniqueness
     * (FI1.1, FI1.2).
     * @param classroom Classroom to register.
     * @pre `classroom != null`.
     * @post `classroom` is stored in `classroomMap` and, if active, in
     * `activeClassrooms`.
     * @throws IllegalStateException If a classroom with the same code
     * (case-insensitive) is already registered (FI1.2).
     */
    public void addClassroom(Classroom classroom) {
        if (classroom == null) {
            throw new IllegalArgumentException();
        }
        String key = normalizeId(classroom.getId());
        //By class invariant, activeClassrooms is a subset of classroomMap, so checking classroomMap suffices (FI1.2, FI4.11).
        if (classroomMap.containsKey(key)) {
            throw new IllegalStateException();
        }
        classroomMap.put(key, classroom);
        if (!classroom.isDeleted()) {
            activeClassrooms.add(classroom);
        }
    }

    /**
     * @brief Removes a classroom either permanently or logically (FI1.8,
     * FI4.11).
     * @param id Classroom code (case-insensitive).
     * @param permanent `true` to remove permanently, `false` to mark as
     * logically deleted.
     * @pre `id != null`.
     * @post If `permanent` is `true`, the classroom is absent from both
     * `classroomMap` and `activeClassrooms`; if `false`, the classroom remains
     * in `classroomMap` with `isDeleted() == true` and is absent from
     * `activeClassrooms` (FI4.11).
     * @return `true` if removed or marked deleted, `false` if not found (or
     * already logically deleted when `permanent` is `false`).
     */
    public boolean removeClassroom(String id, boolean permanent) {
        if (id == null) {
            throw new IllegalArgumentException();
        }
        String key = normalizeId(id);
        Classroom classroom = classroomMap.get(key);
        //Classroom not found in the registry.
        if (classroom == null) {
            return false;
        }
        //Permanent removal: delete from map and from active set (safe no-op if already logically deleted).
        if (permanent) {
            classroomMap.remove(key);
            activeClassrooms.remove(classroom);
            return true;
        }
        //Logical deletion requested, but classroom is already deleted.
        if (classroom.isDeleted()) {
            return false;
        }
        //Logical deletion: remove from active set and keep historical record in map (FI4.11).
        activeClassrooms.remove(classroom);
        classroom.markDeleted();
        return true;
    }

    /**
     * @brief Removes all of the classrooms present in the registry.
     * @post The registry is empty.
     */
    public void clearClassrooms() {
        //Clear both structures together to preserve the class invariant (e.g., before reloading from file).
        classroomMap.clear();
        activeClassrooms.clear();
    }

    /**
     * @brief Restores a logically deleted classroom and re-inserts it into
     * `activeClassrooms`.
     * @param id Classroom code (case-insensitive).
     * @pre `id != null`.
     * @post The classroom has `isDeleted() == false` and is present in
     * `activeClassrooms`.
     * @return `true` if the classroom was deleted and restored, `false` if
     * already active.
     * @throws IllegalArgumentException If no classroom exists for `id`.
     */
    public boolean restoreClassroom(String id) {
        if (id == null) {
            throw new IllegalArgumentException();
        }
        Classroom classroom = classroomMap.get(normalizeId(id));
        //Classroom not found in the registry.
        if (classroom == null) {
            throw new IllegalArgumentException();
        }
        //Classroom is already active: nothing to restore.
        if (!classroom.isDeleted()) {
            return false;
        }
        //Restore logically deleted classroom and re-insert into active set.
        classroom.unmarkDeleted();
        activeClassrooms.add(classroom);
        return true;
    }

    /**
     * @brief Returns the classroom associated with the given code
     * (case-insensitive).
     * @param id Classroom code.
     * @param allowDeleted `true` to include logically deleted classrooms,
     * `false` for active ones only.
     * @pre `id != null`.
     * @post The registry state is unchanged.
     * @return Matching `Classroom`, or `null` if not found (or deleted when
     * `allowDeleted` is `false`).
     */
    public Classroom getClassroom(String id, boolean allowDeleted) {
        if (id == null) {
            throw new IllegalArgumentException();
        }
        Classroom classroom = classroomMap.get(normalizeId(id));
        //Classroom not found in the registry.
        if (classroom == null) {
            return null;
        }
        //Classroom is logically deleted and caller requested active classrooms only.
        if (classroom.isDeleted() && !allowDeleted) {
            return null;
        }
        return classroom;
    }

    /**
     * @brief Returns an unmodifiable view of active classrooms sorted by code
     * (FI1.10).
     * @post The registry state is unchanged and the returned set is non-null.
     * @return Unmodifiable sorted set of active classrooms.
     */
    public SortedSet<Classroom> getActiveClassrooms() {
        return Collections.unmodifiableSortedSet(activeClassrooms);
    }

    /**
     * @brief Returns an unmodifiable view of all classrooms, including
     * logically deleted ones (FI4.2, FI4.11, FI5.2).
     * @post The registry state is unchanged and the returned collection is
     * non-null.
     * @return Unmodifiable collection of all registered classrooms.
     */
    public Collection<Classroom> getAllClassrooms() {
        return Collections.unmodifiableCollection(classroomMap.values());
    }

    //Normalizes a classroom code (trim + lowercase) for case-insensitive map keys (FI1.2); null is guarded by public callers.
    private static String normalizeId(String id) {
        return id.trim().toLowerCase(Locale.ROOT);
    }

    //Matches query as a case-insensitive substring of classroom code (FI1.12) or name (FI1.11), inputs are validated by allMatching.
    private static boolean matchesQuery(Classroom classroom, String query) {
        return normalizeId(classroom.getId()).contains(query) || classroom.getName().toLowerCase(Locale.ROOT).contains(query);
    }
}

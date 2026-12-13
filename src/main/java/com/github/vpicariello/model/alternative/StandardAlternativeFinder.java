package com.github.vpicariello.model.alternative;

import com.github.vpicariello.model.booking.Booking;
import com.github.vpicariello.model.booking.BookingGroup;
import com.github.vpicariello.model.booking.BookingHandler;
import com.github.vpicariello.model.booking.BookingRequest;
import com.github.vpicariello.model.booking.GroupedBooking;
import com.github.vpicariello.model.classroom.Building;
import com.github.vpicariello.model.classroom.Classroom;
import com.github.vpicariello.model.classroom.ClassroomRegistry;
import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.model.time.BookingTime;
import com.github.vpicariello.model.time.BookingTimeInterval;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * @brief Standard implementation of `AlternativeFinder` proposing the best
 * valid replacement for a conflicting recurring series occurrence (UC15,
 * FI3.15-FI3.17, FI3.20).
 *
 * Searches on the same date and with the same duration without mutating the
 * archive, respecting the precedence levels of FI3.15 (classroom-only conflict)
 * and FI3.16 (professor or simultaneous conflict) and the tie-breaking order of
 * FI3.17.
 *
 * @par Invariant
 * `bookingHandler != null`, `classroomRegistry != null`, and
 * `clock != null`.
 *
 * @author Flavia
 * @see Alternative
 * @see AlternativeFinder
 * @see NoOpAlternativeFinder
 */
public class StandardAlternativeFinder implements AlternativeFinder {

    //Booking handler queried read-only to test classroom and professor availability.
    private final BookingHandler bookingHandler;
    //Classroom registry queried read-only to obtain active candidate classrooms.
    private final ClassroomRegistry classroomRegistry;
    //Clock used to reject alternative time slots starting at or before the current instant (FI3.7).
    private final Clock clock;

    /**
     * @brief Creates a `StandardAlternativeFinder` backed by the given archive
     * components.
     * @param bookingHandler Handler managing registered bookings and conflict
     * checks.
     * @param classroomRegistry Registry providing active classrooms and their
     * metadata.
     * @param clock Clock providing the current date and time (FI3.7).
     * @pre `bookingHandler != null`, `classroomRegistry != null`, and `clock !=
     * null`.
     * @throws IllegalArgumentException If any argument is `null`.
     */
    public StandardAlternativeFinder(BookingHandler bookingHandler, ClassroomRegistry classroomRegistry, Clock clock) {
        if (bookingHandler == null || classroomRegistry == null || clock == null) {
            throw new IllegalArgumentException("bookingHandler, classroomRegistry and clock must not be null.");
        }
        this.bookingHandler = bookingHandler;
        this.classroomRegistry = classroomRegistry;
        this.clock = clock;
    }

    /**
     * @brief Finds the single best valid alternative on the same date for a
     * conflicting series occurrence (FI3.15-FI3.17, FI3.20).
     *
     * Returns `Optional.empty()` for non-series bookings (`SingleBooking`) or
     * when no valid alternative exists.
     *
     * @param failedRequest Failed booking request for a single occurrence.
     * @pre `failedRequest != null` and `!failedRequest.success()`.
     * @post The archive state is unchanged; if present, the returned
     * `Alternative` has `getProposal().success() == true`.
     * @return `Optional` with the optimal `Alternative`, or `Optional.empty()`
     * if none is available.
     * @throws IllegalArgumentException If `failedRequest` is `null` or
     * succeeded.
     */
    @Override
    public Optional<Alternative> findAlternative(BookingRequest failedRequest) {
        if (failedRequest == null || failedRequest.success()) {
            throw new IllegalArgumentException("failedRequest must be non-null and failed.");
        }

        Booking original = failedRequest.getAddedBooking();
        //UC15 (FI3.15-FI3.16) applies exclusively to recurring series occurrences (GroupedBooking).
        if (!(original instanceof GroupedBooking)) {
            return Optional.empty();
        }

        //BookingRequest.failure guarantees at least one collision: if there is no professor collision, it is a classroom-only conflict (FI3.15).
        boolean hasProfessorConflict = (failedRequest.getProfessorCollision() != null);
        
        //Look up the requested classroom among active classrooms only (allowDeleted = false) to read its capacity and building (FI3.17).
        Classroom requestedClassroom = classroomRegistry.getClassroom(original.getClassroomId(), false);
        if (requestedClassroom == null) {
            return Optional.empty();
        }

        GroupedBooking originalOccurrence = (GroupedBooking) original;
        BookingGroup group = originalOccurrence.getGroup();
        LocalDate date = original.getDate();
        BookingHour originalStart = original.getStart().getHour();
        BookingHour originalEnd = original.getEnd().getHour();
        int originalStartIdx = originalStart.getIndex();
        int durationSlots = originalEnd.getIndex() - originalStartIdx;
        LocalDateTime now = LocalDateTime.now(clock);

        //Pre-sort candidate classrooms (FI3.17 criteria 3-5) and future time slots (FI3.17 criteria 1-2).
        List<Classroom> alternativeClassrooms = collectAlternativeClassrooms(requestedClassroom);
        List<Integer> alternativeStartIndices = collectAlternativeStartIndices(date, originalStartIdx, durationSlots, now);

        if (!hasProfessorConflict) {
            //FI3.15 (classroom-only conflict) level 1: another active classroom in the same time slot.
            if (isFuture(date, originalStart, now)) {
                Optional<Alternative> sameSlotOtherRoom = findInOtherClassrooms(originalOccurrence, group, date, originalStart, originalEnd, alternativeClassrooms);
                if (sameSlotOtherRoom.isPresent()) {
                    return sameSlotOtherRoom;
                }
            }

            //FI3.15 level 2: another valid future time slot of the same duration in the same classroom.
            Optional<Alternative> otherSlotSameRoom = findInSameClassroom(originalOccurrence, group, requestedClassroom.getId(), date, durationSlots, alternativeStartIndices);
            if (otherSlotSameRoom.isPresent()) {
                return otherSlotSameRoom;
            }

            //FI3.15 level 3: another valid future time slot of the same duration in another active classroom.
            return findInOtherSlotsAndClassrooms(originalOccurrence, group, date, durationSlots, alternativeStartIndices, alternativeClassrooms);
        }

        //FI3.16 (professor conflict or simultaneous classroom+professor conflict) level 1: another future slot in the same classroom.
        Optional<Alternative> otherSlotSameRoom = findInSameClassroom(originalOccurrence, group, requestedClassroom.getId(), date, durationSlots, alternativeStartIndices);
        if (otherSlotSameRoom.isPresent()) {
            return otherSlotSameRoom;
        }

        //FI3.16 level 2: another future slot of the same duration in another active classroom.
        return findInOtherSlotsAndClassrooms(originalOccurrence, group, date, durationSlots, alternativeStartIndices, alternativeClassrooms);
    }

    //Tests alternative classrooms (already sorted by FI3.17 criteria 3-5) on a fixed time slot; the first valid match is optimal.
    private Optional<Alternative> findInOtherClassrooms(GroupedBooking original, BookingGroup group, LocalDate date, BookingHour startHour, BookingHour endHour, List<Classroom> alternativeClassrooms) {
        for (Classroom altRoom : alternativeClassrooms) {
            BookingRequest proposal = tryCandidate(group, altRoom.getId(), date, startHour, endHour);
            if (proposal != null) {
                return Optional.of(new Alternative(original, proposal));
            }
        }
        return Optional.empty();
    }

    //Tests future alternative time slots (already sorted by FI3.17 criteria 1-2) in the requested classroom; the first valid match is optimal.
    private Optional<Alternative> findInSameClassroom(GroupedBooking original, BookingGroup group, String classroomId, LocalDate date, int durationSlots, List<Integer> alternativeStartIndices) {
        for (int startIdx : alternativeStartIndices) {
            BookingHour startHour = BookingHour.HOURS.get(startIdx);
            BookingHour endHour = BookingHour.HOURS.get(startIdx + durationSlots);
            BookingRequest proposal = tryCandidate(group, classroomId, date, startHour, endHour);
            if (proposal != null) {
                return Optional.of(new Alternative(original, proposal));
            }
        }
        return Optional.empty();
    }

    //Tests future alternative time slots (outer, criteria 1-2) combined with alternative classrooms (inner, criteria 3-5) in exact FI3.17 lexicographic order.
    private Optional<Alternative> findInOtherSlotsAndClassrooms(GroupedBooking original, BookingGroup group, LocalDate date, int durationSlots, List<Integer> alternativeStartIndices, List<Classroom> alternativeClassrooms) {
        for (int startIdx : alternativeStartIndices) {
            BookingHour startHour = BookingHour.HOURS.get(startIdx);
            BookingHour endHour = BookingHour.HOURS.get(startIdx + durationSlots);
            for (Classroom altRoom : alternativeClassrooms) {
                BookingRequest proposal = tryCandidate(group, altRoom.getId(), date, startHour, endHour);
                if (proposal != null) {
                    return Optional.of(new Alternative(original, proposal));
                }
            }
        }
        return Optional.empty();
    }

    //Validates a single candidate without mutating BookingHandler or BookingGroup; returns the successful request or null on conflict.
    private BookingRequest tryCandidate(BookingGroup group, String classroomId, LocalDate date, BookingHour startHour, BookingHour endHour) {
        BookingTimeInterval interval = new BookingTimeInterval(new BookingTime(date, startHour), new BookingTime(date, endHour));
        //Fast O(log n) pre-check: rules out classroom overlaps and prevents duplicate-booking exceptions in BookingHandler.
        if (!bookingHandler.isClassroomAvailable(classroomId, interval)) {
            return null;
        }
        GroupedBooking candidate = new GroupedBooking(group, classroomId, date, startHour, endHour);
        BookingRequest candidateRequest = bookingHandler.requestBooking(candidate);
        return candidateRequest.success() ? candidateRequest : null;
    }

    //Collects active classrooms other than requestedClassroom with capacity >= requested capacity, sorted by FI3.17 criteria 3, 4, and 5.
    private List<Classroom> collectAlternativeClassrooms(final Classroom requestedClassroom) {
        final int requestedCapacity = requestedClassroom.getCapacity();
        final Building requestedBuilding = requestedClassroom.getBuilding();
        List<Classroom> candidates = new ArrayList<>();

        for (Classroom classroom : classroomRegistry.getActiveClassrooms()) {
            if (classroom.getId().equalsIgnoreCase(requestedClassroom.getId())) {
                continue;
            }
            if (classroom.getCapacity() < requestedCapacity) {
                continue;
            }
            candidates.add(classroom);
        }

        Collections.sort(candidates, new Comparator<Classroom>() {
            @Override
            public int compare(Classroom a, Classroom b) {
                //Criterion 3: capacity closest to the requested classroom (both are >= requestedCapacity).
                int capCmp = Integer.compare(a.getCapacity() - requestedCapacity, b.getCapacity() - requestedCapacity);
                if (capCmp != 0) {
                    return capCmp;
                }
                //Criterion 4: prefer classrooms in the same building as the requested classroom.
                int buildingRankA = Objects.equals(a.getBuilding(), requestedBuilding) ? 0 : 1;
                int buildingRankB = Objects.equals(b.getBuilding(), requestedBuilding) ? 0 : 1;
                int buildingCmp = Integer.compare(buildingRankA, buildingRankB);
                if (buildingCmp != 0) {
                    return buildingCmp;
                }
                //Criterion 5: first classroom in code order.
                return a.compareTo(b);
            }
        });

        return candidates;
    }

    //Collects valid future start-hour indices on the same date for the given duration (excluding originalStartIdx), sorted by FI3.17 criteria 1 and 2.
    private static List<Integer> collectAlternativeStartIndices(LocalDate date, final int originalStartIdx, int durationSlots, LocalDateTime now) {
        List<Integer> indices = new ArrayList<>();
        //Latest valid start index so that start + durationSlots ends at or before 20:00 (last index of HOURS, FI3.8).
        int maxStartIdx = BookingHour.HOURS.size() - 1 - durationSlots;

        for (int idx = 0; idx <= maxStartIdx; idx++) {
            if (idx == originalStartIdx) {
                continue;
            }
            if (isFuture(date, BookingHour.HOURS.get(idx), now)) {
                indices.add(idx);
            }
        }

        Collections.sort(indices, new Comparator<Integer>() {
            @Override
            public int compare(Integer a, Integer b) {
                //Criterion 1: start time closest to originalStartIdx (each index step equals 15 minutes).
                int distCmp = Integer.compare(Math.abs(a - originalStartIdx), Math.abs(b - originalStartIdx));
                if (distCmp != 0) {
                    return distCmp;
                }
                //Criterion 2: on tie, prefer the earlier start time.
                return Integer.compare(a, b);
            }
        });

        return indices;
    }

    //Returns true only if the candidate slot starts strictly after 'now' (FI3.7).
    private static boolean isFuture(LocalDate date, BookingHour startHour, LocalDateTime now) {
        LocalDateTime candidateStart = LocalDateTime.of(date, LocalTime.of(startHour.getHour(), startHour.getMinute()));
        return candidateStart.isAfter(now);
    }
}

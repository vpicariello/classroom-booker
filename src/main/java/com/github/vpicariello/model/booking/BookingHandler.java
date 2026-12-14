package com.github.vpicariello.model.booking;

import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.model.time.BookingTime;
import com.github.vpicariello.model.time.BookingTimeInterval;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Central manager for classroom bookings, recurring series, conflict detection, querying, and cancellation (BF3, BF4, FI1.9, FI2.8, FI3.1-FI3.14, FI4.1-FI4.11).
 *
 * Indexes active and historical bookings by classroom identifier and by
 * professor email (each backed by a {@code BookingList})
 * to verify classroom and professor conflicts in {@code O(log n)} time. Uses an
 * externally provided {@code Clock} for past vs. future checks (FI1.9, FI2.8,
 * FI4.8-FI4.11) so unit tests remain deterministic (V4). Rejecting new bookings
 * in the past (FI3.7) is enforced by {@code Archive} so persistence can reload
 * historical bookings without bypassing conflict checks.
 *
 * Deliberately operates exclusively on {@code String} resource keys ({@code classroomId}
 * and {@code professorEmail}) to avoid coupling {@code model.booking} to {@code model.classroom}
 * or {@code model.professor}.
 *
 * @par Invariant
 * {@code clock}, {@code classroomBookings}, {@code professorBookings}, {@code bookings}, and
 * {@code bookingGroups} are non-null. Every {@code Booking} in {@code bookings} appears in the
 * {@code BookingList} for its normalized classroom id and in the
 * {@code BookingList} for its normalized professor email, and vice versa.
 * Every {@code BookingList} maintains mutually non-overlapping bookings.
 *
 * @author Francesco
 * @see Booking
 * @see BookingGroup
 * @see BookingRequest
 * @see GroupBookingRequest
 * @see BookingList
 */
public class BookingHandler {

    /**
     * External clock providing the current instant for past/future checks (FI1.9, FI2.8, FI4.10).
     */
    private final Clock clock;

    /**
     * Map from normalized classroom identifier to its {@code BookingList}.
     */
    private final Map<String, BookingList> classroomBookings;

    /**
     * Map from normalized lowercase professor email to their {@code BookingList}.
     */
    private final Map<String, BookingList> professorBookings;

    /**
     * Set of all registered bookings (single bookings and series occurrences).
     */
    private final Set<Booking> bookings;

    /**
     * Set of all registered recurring booking groups.
     */
    private final Set<BookingGroup> bookingGroups;

    /**
     * Creates an empty {@code BookingHandler} backed by the specified {@code Clock}.
     *
     * @param clock Clock used to determine the current date and time.
     *
     * @pre {@code clock != null}.
     * @post All internal collections are empty.
     * @throws IllegalArgumentException If {@code clock} is null.
     */
    public BookingHandler(@NotNull Clock clock) {
        if (clock == null) {
            throw new IllegalArgumentException("clock must not be null.");
        }

        this.clock = clock;
        this.classroomBookings = new HashMap<>();
        this.professorBookings = new HashMap<>();
        this.bookings = new HashSet<>();
        this.bookingGroups = new HashSet<>();
    }

    /**
     * Evaluates a single booking for conflicts without modifying state (FI3.11-FI3.13, UC12, UC14).
     *
     * If there is either a classroom or professor conflict (or both), they are
     * reported through a failed {@code BookingRequest}. If conflict-free,
     * returns a successful {@code BookingRequest} whose {@code apply()}
     * registers the booking. Historical bookings are allowed here so persistence
     * can reload saved data; past-date rejection (FI3.7) is enforced by {@code Archive}.
     *
     * @param booking Candidate booking to validate.
     * @return {@code BookingRequest} representing either a deferred insertion or a
     *         detailed conflict report.
     *
     * @pre {@code booking != null} and {@code booking} is not already registered in {@code bookings}.
     * @post The handler state is unchanged until {@code apply()} is called on a
     *       successful returned request.
     *
     * @throws IllegalArgumentException If {@code booking} is null or already registered.
     */
    public @NotNull BookingRequest requestBooking(@NotNull Booking booking) {
        if (booking == null) {
            throw new IllegalArgumentException("booking must not be null.");
        }

        if (bookings.contains(booking)) {
            throw new IllegalArgumentException("booking is already registered.");
        }

        return evaluateBooking(booking);
    }

    /**
     * Evaluates all occurrences of a recurring {@code BookingGroup} atomically (FI3.11-FI3.14, UC13, UC14).
     *
     * Validates every occurrence in {@code group} and collects all conflicting
     * single-occurrence requests instead of stopping at the first conflict
     * (FI3.13). If at least one occurrence conflicts, returns a failed
     * {@code GroupBookingRequest} without registering any occurrence (FI3.14).
     * Otherwise returns a successful {@code GroupBookingRequest} whose {@code apply()}
     * registers {@code group} and all its occurrences atomically. Historical
     * occurrences are allowed here so persistence can reload saved series;
     * past-date rejection (FI3.7) is enforced by {@code Archive}.
     *
     * @param group Recurring series to validate.
     * @return {@code GroupBookingRequest} with {@code success() == true} if all occurrences
     *         are conflict-free, or {@code success() == false} containing all failed
     *         occurrence requests.
     *
     * @pre {@code group != null}, {@code group} is not already registered in {@code bookingGroups},
     *      and {@code group} contains at least one occurrence.
     * @post The handler state is unchanged until {@code apply()} is called on a
     *       successful returned request.
     *
     * @throws IllegalArgumentException If {@code group} is null, already registered, or has no occurrences.
     */
    public @NotNull GroupBookingRequest requestBooking(@NotNull BookingGroup group) {
        if (group == null) {
            throw new IllegalArgumentException("group must not be null.");
        }

        if (bookingGroups.contains(group)) {
            throw new IllegalArgumentException("group is already registered.");
        }

        if (group.getBookings().size() == 0) {
            throw new IllegalArgumentException("group must contain at least one occurrence.");
        }

        List<BookingRequest> failedRequests = new ArrayList<>();
        for (Booking occurrence : group.getBookings()) {
            BookingRequest request = evaluateBooking(occurrence);
            if (!request.success()) {
                failedRequests.add(request);
            }
        }

        if (!failedRequests.isEmpty()) {
            return GroupBookingRequest.failure(failedRequests);
        }

        return GroupBookingRequest.success(group, () -> registerGroup(group));
    }

    /**
     * Queries registered bookings matching optional classroom, professor, and date-range filters in chronological order (FI4.1-FI4.5, FI4.13, UC16).
     *
     * Any {@code null} filter parameter is ignored. When both {@code from} and {@code to} are
     * provided, {@code to} must not precede {@code from} (FI4.13) and both endpoints are
     * inclusive (FI4.4).
     *
     * @param classroomId    Optional classroom identifier filter (case-insensitive), or {@code null}.
     * @param professorEmail Optional professor email filter (case-insensitive), or {@code null}.
     * @param from           Optional inclusive lower bound date, or {@code null}.
     * @param to             Optional inclusive upper bound date, or {@code null}.
     * @return Unmodifiable list of matching bookings ordered by date and start hour (FI4.1).
     *
     * @pre If {@code from != null} and {@code to != null}, then {@code !to.isBefore(from)} (FI4.13).
     * @post The handler state is unchanged.
     *
     * @throws IllegalArgumentException If both {@code from} and {@code to} are non-null and
     *                                  {@code to.isBefore(from)} (FI4.13).
     */
    public @NotNull List<Booking> findBookings(
            @Nullable String classroomId,
            @Nullable String professorEmail,
            @Nullable LocalDate from,
            @Nullable LocalDate to
    ) {
        if (from != null && to != null && to.isBefore(from)) {
            throw new IllegalArgumentException("to date must not precede from date.");
        }

        String classroomKey = (classroomId == null) ? null : normalizeKey(classroomId);
        String professorKey = (professorEmail == null) ? null : normalizeKey(professorEmail);

        Iterable<Booking> candidates;
        if (classroomKey != null) {
            BookingList list = classroomBookings.get(classroomKey);
            if (list == null) {
                return Collections.emptyList();
            }
            candidates = list;
        } else if (professorKey != null) {
            BookingList list = professorBookings.get(professorKey);
            if (list == null) {
                return Collections.emptyList();
            }
            candidates = list;
        } else {
            candidates = bookings;
        }

        List<Booking> result = new ArrayList<>();
        for (Booking booking : candidates) {
            if (classroomKey != null && !normalizeKey(booking.getClassroomId()).equals(classroomKey)) {
                continue;
            }
            if (professorKey != null && !normalizeKey(booking.getProfessorEmail()).equals(professorKey)) {
                continue;
            }
            if (from != null && booking.getDate().isBefore(from)) {
                continue;
            }
            if (to != null && booking.getDate().isAfter(to)) {
                continue;
            }
            result.add(booking);
        }

        result.sort(Comparator.comparing((Booking b) -> b.getStart())
                .thenComparing(b -> b.getEnd())
                .thenComparing(b -> normalizeKey(b.getClassroomId()))
                .thenComparing(b -> normalizeKey(b.getProfessorEmail())));

        return Collections.unmodifiableList(result);
    }

    /**
     * Checks whether the classroom identified by {@code classroomId} has no overlapping booking during {@code interval} (FI3.1, FI3.15-FI3.16, UC11).
     *
     * @param classroomId Identifier of the classroom to check (case-insensitive).
     * @param interval    Valid booking time interval to test.
     * @return {@code true} if no registered booking for {@code classroomId} overlaps
     *         {@code interval}, {@code false} otherwise.
     *
     * @pre {@code classroomId} is non-null and non-blank; {@code interval != null}.
     * @post The handler state is unchanged.
     */
    public boolean isClassroomAvailable(@NotNull String classroomId, @NotNull BookingTimeInterval interval) {
        if (classroomId == null || classroomId.trim().isEmpty()) {
            throw new IllegalArgumentException("classroomId must not be null or blank.");
        }

        if (interval == null) {
            throw new IllegalArgumentException("interval must not be null.");
        }

        BookingList list = classroomBookings.get(normalizeKey(classroomId));
        if (list == null || list.size() == 0) {
            return true;
        }

        Booking probe = new SingleBooking(
                classroomId,
                "availability-probe",
                interval.getStart().getDate(),
                interval.getStart().getHour(),
                interval.getEnd().getHour(),
                "availability-probe",
                ActivityType.OTHER
        );

        return list.requestBooking(probe).success();
    }

    /**
     * Counts future bookings currently scheduled in the specified classroom (FI1.9, UC3).
     *
     * @param classroomId Classroom identifier (case-insensitive).
     * @return Number of bookings for {@code classroomId} starting strictly after the current instant.
     *
     * @pre {@code classroomId} is non-null and non-blank.
     * @post The handler state is unchanged.
     */
    public int countFutureBookings(@NotNull String classroomId) {
        if (classroomId == null || classroomId.trim().isEmpty()) {
            throw new IllegalArgumentException("classroomId must not be null or blank.");
        }

        BookingList list = classroomBookings.get(normalizeKey(classroomId));
        if (list == null) {
            return 0;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        int count = 0;
        for (Booking booking : list) {
            if (isFuture(booking, now)) {
                count++;
            }
        }

        return count;
    }

    /**
     * Checks whether the specified classroom has at least one past or ongoing booking (FI1.2, FI4.11, UC3).
     *
     * Used by {@code Archive} to decide between permanent removal and logical deletion.
     *
     * @param classroomId Classroom identifier (case-insensitive).
     * @return {@code true} if at least one booking for {@code classroomId} started at or
     *         before the current instant, {@code false} otherwise.
     *
     * @pre {@code classroomId} is non-null and non-blank.
     * @post The handler state is unchanged.
     */
    public boolean hasPastBookings(@NotNull String classroomId) {
        if (classroomId == null || classroomId.trim().isEmpty()) {
            throw new IllegalArgumentException("classroomId must not be null or blank.");
        }

        BookingList list = classroomBookings.get(normalizeKey(classroomId));
        if (list == null) {
            return false;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        for (Booking booking : list) {
            if (!isFuture(booking, now)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Removes a single future booking or single future series occurrence (FI4.6, FI4.7, FI4.10, UC17).
     *
     * Refuses to cancel bookings that have already started or ended according
     * to {@code clock} (FI4.10). If {@code booking} is a {@code GroupedBooking}, removes only
     * that occurrence from its owning {@code BookingGroup}, leaving other occurrences
     * intact (FI4.6).
     *
     * @param booking Future booking to cancel.
     * @return {@code true} if {@code booking} was registered and removed, {@code false} if not found.
     *
     * @pre {@code booking != null} and {@code booking} starts strictly after the current instant (FI4.10).
     * @post {@code booking} is absent from {@code bookings}, both index lists, and (if
     *       grouped) its {@code BookingGroup}.
     *
     * @throws IllegalStateException If {@code booking} has already started or ended (FI4.10).
     */
    public boolean removeBooking(@NotNull Booking booking) {
        if (booking == null) {
            throw new IllegalArgumentException("booking must not be null.");
        }

        if (!isFuture(booking, LocalDateTime.now(clock))) {
            throw new IllegalStateException("Cannot remove a booking that has already started or ended.");
        }

        if (!bookings.contains(booking)) {
            return false;
        }

        unregisterBooking(booking);
        return true;
    }

    /**
     * Removes a recurring booking group and its occurrences from the handler (FI4.8, UC18).
     *
     * @param group Recurring booking group to remove.
     * @return {@code true} if {@code group} was registered and removed, {@code false} otherwise.
     *
     * @pre {@code group != null}.
     * @post {@code group} and its removed occurrences are absent from {@code bookingGroups},
     *       {@code bookings}, and both index lists.
     */
    public boolean removeBookingGroup(@NotNull BookingGroup group) {
        if (group == null) {
            throw new IllegalArgumentException("group must not be null.");
        }

        if (!bookingGroups.remove(group)) {
            return false;
        }

        for (Booking occurrence : group.getBookings()) {
            bookings.remove(occurrence);
            removeFromIndex(classroomBookings, normalizeKey(occurrence.getClassroomId()), occurrence);
            removeFromIndex(professorBookings, normalizeKey(occurrence.getProfessorEmail()), occurrence);
        }

        return true;
    }

    /**
     * Removes all future bookings associated with the specified classroom while preserving past ones (FI1.9, FI4.11, UC3).
     *
     * @param classroomId Classroom identifier (case-insensitive).
     * @return Number of future bookings removed.
     *
     * @pre {@code classroomId} is non-null and non-blank.
     * @post No future booking for {@code classroomId} remains registered; past
     *       bookings remain intact (FI4.11).
     */
    public int removeFutureBookings(@NotNull String classroomId) {
        if (classroomId == null || classroomId.trim().isEmpty()) {
            throw new IllegalArgumentException("classroomId must not be null or blank.");
        }

        BookingList list = classroomBookings.get(normalizeKey(classroomId));
        return removeFutureFromList(list);
    }

    /**
     * Removes all future bookings associated with the specified professor while preserving past ones (FI2.8, FI4.11, UC8).
     *
     * @param professorEmail Professor's institutional email (case-insensitive).
     * @return Number of future bookings removed.
     *
     * @pre {@code professorEmail} is non-null and non-blank.
     * @post No future booking for {@code professorEmail} remains registered; past
     *       bookings remain intact (FI4.11).
     */
    public int removeFutureBookingsByProfessor(@NotNull String professorEmail) {
        if (professorEmail == null || professorEmail.trim().isEmpty()) {
            throw new IllegalArgumentException("professorEmail must not be null or blank.");
        }

        BookingList list = professorBookings.get(normalizeKey(professorEmail));
        return removeFutureFromList(list);
    }

    /**
     * Removes all bookings (including past ones and series occurrences) matching {@code predicate}.
     *
     * Used during startup recovery (FI5.6) to discard bookings referencing missing classrooms
     * or professors, bypassing the future-only restriction of {@link #removeBooking(Booking)}.
     * Empty recurring groups are automatically removed.
     *
     * @param predicate Predicate identifying bookings to discard.
     * @return Number of discarded bookings.
     *
     * @pre {@code predicate != null}.
     * @post No booking satisfying {@code predicate} remains registered; internal invariants hold.
     *
     * @throws IllegalArgumentException If {@code predicate} is null.
     */
    public int discardBookingsIf(@NotNull Predicate<Booking> predicate) {
        if (predicate == null) {
            throw new IllegalArgumentException("predicate must not be null.");
        }

        List<Booking> toRemove = new ArrayList<>();
        for (Booking booking : bookings) {
            if (predicate.test(booking)) {
                toRemove.add(booking);
            }
        }

        for (Booking booking : toRemove) {
            unregisterBooking(booking);
        }

        return toRemove.size();
    }

    /**
     * Removes all bookings from the handler, both single and grouped.
     *
     * @post All internal collections in this handler are empty.
     */
    public void clearBookings() {
        classroomBookings.clear();
        professorBookings.clear();
        bookings.clear();
        bookingGroups.clear();
    }

    /**
     * Returns an immutable view of all registered bookings, both single and grouped.
     *
     * @return Non-null unmodifiable set of registered bookings.
     */
    public @NotNull Set<Booking> getBookings() {
        return Collections.unmodifiableSet(bookings);
    }

    /**
     * Returns an immutable view of all registered booking groups.
     *
     * @return Non-null unmodifiable set of registered booking groups.
     */
    public @NotNull Set<BookingGroup> getBookingGroups() {
        return Collections.unmodifiableSet(bookingGroups);
    }

    private BookingRequest evaluateBooking(Booking booking) {
        String classroomKey = normalizeKey(booking.getClassroomId());
        String professorKey = normalizeKey(booking.getProfessorEmail());

        BookingList classroomList = classroomBookings.get(classroomKey);
        BookingList professorList = professorBookings.get(professorKey);

        BookingRequest classroomRequest = (classroomList == null) ? null : classroomList.requestBooking(booking);
        BookingRequest professorRequest = (professorList == null) ? null : professorList.requestBooking(booking);

        Collision classroomCollision = (classroomRequest != null && !classroomRequest.success())
                ? classroomRequest.getClassroomCollision()
                : null;
        Collision professorCollision = (professorRequest != null && !professorRequest.success())
                ? professorRequest.getProfessorCollision()
                : null;

        if (classroomCollision != null || professorCollision != null) {
            return BookingRequest.failure(booking, classroomCollision, professorCollision);
        }

        return BookingRequest.success(booking, () -> registerBooking(booking));
    }

    private void registerBooking(Booking booking) throws IOException {
        String classroomKey = normalizeKey(booking.getClassroomId());
        String professorKey = normalizeKey(booking.getProfessorEmail());

        BookingList classroomList = classroomBookings.computeIfAbsent(classroomKey, k -> new BookingList(false));
        BookingList professorList = professorBookings.computeIfAbsent(professorKey, k -> new BookingList(true));

        BookingRequest classroomRequest = classroomList.requestBooking(booking);
        BookingRequest professorRequest = professorList.requestBooking(booking);

        if (!classroomRequest.success() || !professorRequest.success()) {
            throw new IllegalStateException("Cannot apply stale BookingRequest due to a newly introduced conflict.");
        }

        classroomRequest.apply();
        professorRequest.apply();
        bookings.add(booking);
    }

    private void registerGroup(BookingGroup group) throws IOException {
        for (Booking occurrence : group.getBookings()) {
            if (!evaluateBooking(occurrence).success()) {
                throw new IllegalStateException("Cannot apply stale GroupBookingRequest due to a newly introduced conflict.");
            }
        }

        for (Booking occurrence : group.getBookings()) {
            registerBooking(occurrence);
        }

        bookingGroups.add(group);
    }

    private int removeFutureFromList(BookingList list) {
        if (list == null || list.size() == 0) {
            return 0;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        List<Booking> toRemove = new ArrayList<>();
        for (Booking booking : list) {
            if (isFuture(booking, now)) {
                toRemove.add(booking);
            }
        }

        for (Booking booking : toRemove) {
            unregisterBooking(booking);
        }

        return toRemove.size();
    }

    private void unregisterBooking(Booking booking) {
        bookings.remove(booking);
        removeFromIndex(classroomBookings, normalizeKey(booking.getClassroomId()), booking);
        removeFromIndex(professorBookings, normalizeKey(booking.getProfessorEmail()), booking);

        if (booking instanceof GroupedBooking) {
            GroupedBooking grouped = (GroupedBooking) booking;
            BookingGroup group = grouped.getGroup();
            group.removeOccurrence(grouped);
            if (group.getBookings().size() == 0) {
                bookingGroups.remove(group);
            }
        }
    }

    private static void removeFromIndex(Map<String, BookingList> index, String key, Booking booking) {
        BookingList list = index.get(key);
        if (list == null) {
            return;
        }

        list.remove(booking);
        if (list.size() == 0) {
            index.remove(key);
        }
    }

    private static boolean isFuture(Booking booking, LocalDateTime now) {
        BookingTime start = booking.getStart();
        BookingHour hour = start.getHour();
        LocalDateTime startDateTime = LocalDateTime.of(
                start.getDate(),
                LocalTime.of(hour.getHour(), hour.getMinute())
        );
        return startDateTime.isAfter(now);
    }

    private static String normalizeKey(String key) {
        return key.trim().toLowerCase(Locale.ROOT);
    }
}

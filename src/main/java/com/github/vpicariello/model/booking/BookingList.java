package com.github.vpicariello.model.booking;

import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.NavigableSet;
import java.util.TreeSet;

/**
 * Chronologically ordered collection of non-overlapping bookings for a
 * single resource (either a professor or a classroom) (FI3.11-FI3.13, FI4.1).
 *
 * Maintains bookings sorted by start timestamp in a {@code NavigableSet} so that
 * overlap checks against the immediately preceding and following bookings run
 * in {@code O(log n)} time.
 *
 * @author Francesco
 * @par Invariant
 * {@code bookings} is not null, ordered ascending by {@code START_TIME_COMPARATOR}, and
 * contains mutually non-overlapping bookings.
 * @see Booking
 * @see BookingRequest
 */
public class BookingList implements Iterable<Booking> {

    /**
     * Comparator ordering bookings chronologically by start timestamp.
     */
    private static final Comparator<Booking> START_TIME_COMPARATOR = Comparator.comparing((Booking b) -> b.getStart());

    /**
     * Navigable set storing non-overlapping bookings ordered by start time.
     */
    private final NavigableSet<Booking> bookings;

    /**
     * Whether conflicts detected on this list belong to a professor timeline rather than a classroom timeline.
     */
    private final boolean professorList;

    /**
     * Creates an empty booking list ordered by start timestamp.
     *
     * @post {@code size() == 0} and {@code getValues()} is empty.
     */
    public BookingList() {
        this(false);
    }

    /**
     * Creates an empty booking list configured for either a classroom or a professor timeline.
     *
     * @param professorList {@code true} if collisions should be reported as professor collisions,
     *                      {@code false} if they should be reported as classroom collisions.
     * @post {@code size() == 0} and {@code getValues()} is empty.
     */
    BookingList(boolean professorList) {
        this.bookings = new TreeSet<>(START_TIME_COMPARATOR);
        this.professorList = professorList;
    }

    /**
     * Evaluates whether {@code booking} can be inserted without overlapping existing entries (FI3.11-FI3.13, UC14).
     *
     * Calling this method does not immediately cause a change in the list, instead a
     * {@code BookingRequest} is returned.
     * If the request is successful, calling {@code BookingRequest.apply()} will apply the modification.
     * If a conflict is found, this method returns a failed {@code BookingRequest}
     * that carries information about the conflict.
     *
     * @param booking Candidate booking to check for insertion.
     * @return A {@code BookingRequest} representing either a deferred insertion or a
     * conflict report.
     * @pre {@code booking != null}.
     * @post The list is unchanged until {@code BookingRequest.apply()} is invoked on a successful
     * returned request.
     */
    public @NotNull BookingRequest requestBooking(@NotNull Booking booking) {
        if (booking == null) {
            throw new IllegalArgumentException("booking must not be null.");
        }

        Booking prev = bookings.floor(booking);
        Booking next = bookings.higher(booking);

        Booking collidingBefore = (prev != null && prev.overlaps(booking.getPeriod())) ? prev : null;
        Booking collidingAfter = (next != null && next.overlaps(booking.getPeriod())) ? next : null;

        if (collidingBefore != null || collidingAfter != null) {
            Collision collision = new Collision(collidingBefore, collidingAfter);
            if (professorList) {
                return BookingRequest.failure(booking, null, collision);
            }

            return BookingRequest.failure(booking, collision, null);
        }

        return BookingRequest.success(booking, () -> bookings.add(booking));
    }

    /**
     * Removes {@code booking} from this list if present.
     *
     * Verifies equality against the matching start-time entry before removing
     * so bookings sharing a start timestamp with a different object are never evicted.
     *
     * @param booking Booking to remove.
     * @return {@code true} if {@code booking} was present and removed, {@code false} otherwise.
     * @pre {@code booking != null}.
     * @post {@code booking} is no longer stored in {@code bookings}.
     */
    boolean remove(@NotNull Booking booking) {
        if (booking == null) {
            throw new IllegalArgumentException("booking must not be null.");
        }

        Booking candidate = bookings.floor(booking);
        if (candidate != null && candidate.equals(booking)) {
            return bookings.remove(candidate);
        }

        return false;
    }

    /**
     * Returns an unmodifiable navigable set of bookings stored in chronological order (FI4.1).
     *
     * @return Non-null unmodifiable {@code NavigableSet} of bookings ordered by start timestamp.
     */
    public @NotNull NavigableSet<Booking> getValues() {
        return Collections.unmodifiableNavigableSet(bookings);
    }

    /**
     * Returns an iterator traversing the bookings in ascending chronological order.
     *
     * @return Non-null {@code Iterator} over the bookings in this list.
     */
    @Override
    public @NotNull Iterator<Booking> iterator() {
        return Collections.unmodifiableNavigableSet(bookings).iterator();
    }

    /**
     * Returns the number of bookings currently stored in this list.
     *
     * @return Non-negative booking count.
     */
    public int size() {
        return bookings.size();
    }

}

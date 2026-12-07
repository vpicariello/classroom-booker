package com.github.vpicariello.model.booking;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.Iterator;
import java.util.NavigableSet;
import java.util.TreeSet;

/**
 * Chronologically ordered collection of non-overlapping bookings for a
 * single resource (either a professor or a classroom) (FI3.11-FI3.13, FI4.1).
 * <p>
 * Maintains bookings sorted by start timestamp in a {@code NavigableSet} so that
 * overlap checks against the immediately preceding and following bookings run
 * in {@code O(log n)} time.
 *
 * @author Francesco
 * @par Invariant
 * {@code bookings} is non-null, ordered ascending by {@code Booking::getStart}, and
 * contains mutually non-overlapping bookings.
 * @see Booking
 * @see BookingRequest
 */
public class BookingList implements Iterable<Booking> {

    /**
     * Comparator ordering bookings chronologically by start timestamp.
     */
    private static final Comparator<Booking> START_TIME_COMPARATOR = Comparator.comparing(Booking::getStart);

    /**
     * Navigable set storing non-overlapping bookings ordered by start time.
     */
    private final NavigableSet<Booking> bookings;

    /**
     * Creates an empty booking list ordered by start timestamp.
     *
     * @post {@code size() == 0} and {@code getValues()} is empty.
     */
    public BookingList() {
        this.bookings = new TreeSet<>(START_TIME_COMPARATOR);
    }

    /**
     * Evaluates whether {@code booking} can be inserted without overlapping existing entries (FI3.11-FI3.13, UC14).
     * <p>
     * Inspects only the immediate neighbors ({@code floor} and {@code ceiling}) in
     * {@code O(log n)} time without modifying the list. If a conflict is found,
     * returns a failed {@code BookingRequest} carrying the detected
     * {@code Collision}; otherwise returns a successful {@code BookingRequest}
     * whose {@code apply()} inserts {@code booking}.
     *
     * @param booking Candidate booking to check for insertion.
     * @return A {@code BookingRequest} representing either a deferred insertion or a
     * conflict report.
     * @pre {@code booking != null}.
     * @post The list is unchanged until {@code apply()} is invoked on a successful
     * returned request.
     */
    public @Nullable BookingRequest requestBooking(@NotNull Booking booking) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * Returns the navigable set of bookings stored in chronological order (FI4.1).
     *
     * @return Non-null {@code NavigableSet} of bookings ordered by start timestamp.
     */
    public @NotNull NavigableSet<Booking> getValues() {
        return bookings;
    }

    /**
     * Returns an iterator traversing the bookings in ascending chronological order.
     *
     * @return Non-null {@code Iterator} over the bookings in this list.
     */
    @Override
    public @NotNull Iterator<Booking> iterator() {
        return bookings.iterator();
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

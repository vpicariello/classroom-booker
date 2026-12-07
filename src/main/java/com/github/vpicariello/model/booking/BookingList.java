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
 * Maintains bookings sorted by start timestamp in a {@link NavigableSet} so that
 * overlap checks against the immediately preceding and following bookings run
 * in {@code O(log n)} time.
 *
 * @author Francesco
 * @par Invariant
 * {@link bookings} is not null, ordered ascending by {@link START_TIME_COMPARATOR}, and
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
     * Calling this method does not immediately cause a change in the list, instead a
     * {@link BookingRequest} is returned.
     * If the request is successful, calling {@link BookingRequest#apply()} will apply the modification.
     * If a conflict is found, this method returns a failed {@link BookingRequest}
     * that carries information about the conflict.
     *
     * @param booking Candidate booking to check for insertion.
     * @return A {@link BookingRequest} representing either a deferred insertion or a
     * conflict report.
     * @pre {@code booking != null}.
     * @post The list is unchanged until {@link BookingRequest#apply()} is invoked on a successful
     * returned request.
     */
    public @Nullable BookingRequest requestBooking(@NotNull Booking booking) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * Returns the navigable set of bookings stored in chronological order (FI4.1).
     *
     * @return Non-null {@link NavigableSet} of bookings ordered by start timestamp.
     */
    public @NotNull NavigableSet<Booking> getValues() {
        return bookings;
    }

    /**
     * Returns an iterator traversing the bookings in ascending chronological order.
     *
     * @return Non-null {@link Iterator} over the bookings in this list.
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

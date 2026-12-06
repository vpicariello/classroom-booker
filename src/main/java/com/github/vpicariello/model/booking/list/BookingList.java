package com.github.vpicariello.model.booking.list;

import com.github.vpicariello.model.booking.Booking;
import com.github.vpicariello.model.booking.BookingRequest;
import com.github.vpicariello.model.booking.CollisionType;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.Iterator;
import java.util.NavigableSet;
import java.util.TreeSet;

/**
 * @brief Abstract chronologically ordered collection of non-overlapping bookings for a single resource (FI3.11-FI3.13, FI4.1).
 *
 * Maintains bookings sorted by start timestamp in a `NavigableSet` so that
 * overlap checks against the immediately preceding and following bookings run
 * in `O(log n)` time. Subclasses implement `getCollisionType()` to indicate
 * whether conflicts belong to a classroom or a professor.
 *
 * @par Invariant
 * `bookings` is non-null, ordered ascending by `Booking::getStart`, and
 * contains mutually non-overlapping bookings.
 *
 * @author Francesco
 * @see ClassroomBookingList
 * @see ProfessorBookingList
 * @see Booking
 * @see BookingRequest
 */
public abstract class BookingList implements Iterable<Booking> {

    /**
     * @brief Comparator ordering bookings chronologically by start timestamp.
     */
    private static final Comparator<Booking> START_TIME_COMPARATOR = Comparator.comparing(Booking::getStart);

    /**
     * @brief Navigable set storing non-overlapping bookings ordered by start time.
     */
    private final NavigableSet<Booking> bookings;

    /**
     * @brief Creates an empty booking list ordered by start timestamp.
     *
     * @post `size() == 0` and `getValues()` is empty.
     */
    public BookingList() {
        this.bookings = new TreeSet<>(START_TIME_COMPARATOR);
    }

    /**
     * @brief Evaluates whether `booking` can be inserted without overlapping existing entries (FI3.11-FI3.13, UC14).
     *
     * Inspects only the immediate neighbors (`floor` and `ceiling`) in
     * `O(log n)` time without modifying the list. If a conflict is found,
     * returns a failed `BookingRequest` carrying the colliding booking, the
     * adjacent bookings, and the subclass-specific `CollisionType`; otherwise
     * returns a successful `BookingRequest` whose `apply()` inserts `booking`.
     *
     * @param booking Candidate booking to check for insertion.
     * @return A `BookingRequest` representing either a deferred insertion or a
     *         conflict report.
     *
     * @pre `booking != null`.
     * @post The list is unchanged until `apply()` is invoked on a successful
     *       returned request.
     */
    public @NotNull BookingRequest requestBooking(@NotNull Booking booking) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Returns the navigable set of bookings stored in chronological order (FI4.1).
     *
     * @return Non-null `NavigableSet` of bookings ordered by start timestamp.
     */
    public @NotNull NavigableSet<Booking> getValues() {
        return bookings;
    }

    /**
     * @brief Returns an iterator traversing the bookings in ascending chronological order.
     *
     * @return Non-null `Iterator` over the bookings in this list.
     */
    @Override
    public @NotNull Iterator<Booking> iterator() {
        return bookings.iterator();
    }

    /**
     * @brief Returns the number of bookings currently stored in this list.
     *
     * @return Non-negative booking count.
     */
    public int size() {
        return bookings.size();
    }

    /**
     * @brief Returns the `CollisionType` reported when a booking conflicts with an entry in this list.
     *
     * @return Non-null `CollisionType` associated with this list.
     */
    protected abstract @NotNull CollisionType getCollisionType();
}

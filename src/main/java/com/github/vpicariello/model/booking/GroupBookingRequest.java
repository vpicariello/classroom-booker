package com.github.vpicariello.model.booking;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Result of requesting the atomic insertion of a recurring {@code BookingGroup} (FI3.13-FI3.14, UC13, UC14).
 *
 * Implements the same two-step validation/confirmation protocol as
 * {@code BookingRequest} for an entire recurring series: either every occurrence is
 * conflict-free ({@code success() == true}) and can be confirmed atomically via
 * {@code apply()}, or at least one occurrence conflicts ({@code success() == false}) and
 * all failed single-occurrence requests are exposed via {@code getFailedRequests()}
 * without registering any occurrence (FI3.14).
 *
 * Kept separate from {@code BookingRequest} so that {@code success()} alone unambiguously
 * determines which methods may be called.
 *
 * @par Invariant
 * {@code success()} is immutable; when {@code success() == false}, {@code getFailedRequests()}
 * is non-null and non-empty, and every element satisfies {@code !req.success()}.
 *
 * @author Francesco
 * @see BookingRequest
 * @see BookingGroup
 * @see ApplyTask
 * @see BookingHandler
 */
public abstract class GroupBookingRequest {

    /**
     * Package-private constructor for internal concrete implementations.
     * @note Package-private: instances are created exclusively via {@code success} and {@code failure}.
     */
    GroupBookingRequest() {
    }

    /**
     * Creates a successful request for an entire recurring booking group.
     *
     * @param group   Recurring series whose occurrences are all conflict-free.
     * @param onApply Deferred action registering the group and all its occurrences.
     * @return Non-null {@code GroupBookingRequest} with {@code success() == true}.
     *
     * @pre {@code group != null} and {@code onApply != null}.
     * @post The returned request satisfies {@code success() == true}.
     */
    public static @NotNull GroupBookingRequest success(@NotNull BookingGroup group, @NotNull ApplyTask onApply) {
        if (group == null) {
            throw new IllegalArgumentException("group must not be null.");
        }

        if (onApply == null) {
            throw new IllegalArgumentException("onApply must not be null.");
        }

        return new Success(group, onApply);
    }

    /**
     * Creates a failed request aggregating all conflicting occurrences of a series (FI3.13, FI3.14).
     *
     * @param failures Non-empty list of failed single-occurrence {@code BookingRequest}s.
     * @return Non-null {@code GroupBookingRequest} with {@code success() == false}.
     *
     * @pre {@code failures != null}, {@code !failures.isEmpty()}, and every element {@code r} in
     *      {@code failures} satisfies {@code r != null && !r.success()}.
     * @post The returned request satisfies {@code success() == false} and
     *       {@code getFailedRequests()} returns an unmodifiable view of {@code failures}.
     *
     * @throws IllegalArgumentException If {@code failures} is empty or contains a successful request.
     */
    public static @NotNull GroupBookingRequest failure(@NotNull List<BookingRequest> failures) {
        if (failures == null || failures.isEmpty()) {
            throw new IllegalArgumentException("failures must be non-null and non-empty.");
        }

        List<BookingRequest> copy = new ArrayList<>(failures.size());
        for (BookingRequest req : failures) {
            if (req == null || req.success()) {
                throw new IllegalArgumentException("Every entry in failures must be a non-null failed BookingRequest.");
            }
            copy.add(req);
        }

        return new Failure(copy);
    }

    /**
     * Indicates whether all occurrences of the recurring series are conflict-free.
     *
     * @return {@code true} if the series can be applied atomically, {@code false} if one or
     *         more occurrences conflicted.
     */
    public abstract boolean success();

    /**
     * Applies the validated recurring series and executes its wrapped {@code ApplyTask} (FI5.2, FI5.5).
     *
     * @pre {@code success() == true}.
     * @post The {@code BookingGroup} and all its occurrences are registered (and
     *       persisted if wrapped by {@code Archive}).
     *
     * @throws UnsupportedOperationException If {@code success() == false}.
     * @throws IOException                   If the underlying persistence operation fails (FI5.5).
     */
    public abstract void apply() throws IOException;

    /**
     * Returns an unmodifiable collection of all occurrences to be registered for the series.
     *
     * @return Non-null unmodifiable collection of {@code Booking} occurrences.
     *
     * @pre {@code success() == true}.
     * @throws UnsupportedOperationException If {@code success() == false}.
     */
    public abstract @NotNull Collection<Booking> getAddedBookings();

    /**
     * Returns the complete list of single-occurrence requests that failed (FI3.13, FI3.18).
     *
     * @return Non-null, non-empty unmodifiable list of failed {@code BookingRequest}s.
     *
     * @pre {@code success() == false}.
     * @throws UnsupportedOperationException If {@code success() == true}.
     */
    public abstract @NotNull List<BookingRequest> getFailedRequests();

    /**
     * Concrete implementation representing a conflict-free recurring series request.
     */
    private static final class Success extends GroupBookingRequest {

        private final Collection<Booking> addedBookings;
        private final ApplyTask onApply;

        private Success(@NotNull BookingGroup group, @NotNull ApplyTask onApply) {
            this.addedBookings = Collections.unmodifiableCollection(
                    new ArrayList<>(group.getBookings().getValues())
            );
            this.onApply = onApply;
        }

        @Override
        public boolean success() {
            return true;
        }

        @Override
        public void apply() throws IOException {
            onApply.apply();
        }

        @Override
        public @NotNull Collection<Booking> getAddedBookings() {
            return addedBookings;
        }

        @Override
        public @NotNull List<BookingRequest> getFailedRequests() {
            throw new UnsupportedOperationException("Successful group booking request has no failed requests.");
        }
    }

    /**
     * Concrete implementation representing a rejected recurring series request with all failing occurrences.
     */
    private static final class Failure extends GroupBookingRequest {

        private final List<BookingRequest> failedRequests;

        private Failure(@NotNull List<BookingRequest> failedRequests) {
            this.failedRequests = Collections.unmodifiableList(failedRequests);
        }

        @Override
        public boolean success() {
            return false;
        }

        @Override
        public void apply() {
            throw new UnsupportedOperationException("Cannot apply a failed group booking request.");
        }

        @Override
        public @NotNull Collection<Booking> getAddedBookings() {
            throw new UnsupportedOperationException("Failed group booking request has no added bookings.");
        }

        @Override
        public @NotNull List<BookingRequest> getFailedRequests() {
            return failedRequests;
        }
    }
}

package com.github.vpicariello.model.booking;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.Collection;
import java.util.List;

/**
 * @brief Result of requesting the atomic insertion of a recurring `BookingGroup` (FI3.13-FI3.14, UC13, UC14).
 *
 * Implements the same two-step validation/confirmation protocol as
 * `BookingRequest` for an entire recurring series: either every occurrence is
 * conflict-free (`success() == true`) and can be confirmed atomically via
 * `apply()`, or at least one occurrence conflicts (`success() == false`) and
 * all failed single-occurrence requests are exposed via `getFailedRequests()`
 * without registering any occurrence (FI3.14).
 *
 * Kept separate from `BookingRequest` so that `success()` alone unambiguously
 * determines which methods may be called.
 *
 * @par Invariant
 * `success()` is immutable; when `success() == false`, `getFailedRequests()`
 * is non-null and non-empty, and every element satisfies `!req.success()`.
 *
 * @author Francesco
 * @see BookingRequest
 * @see BookingGroup
 * @see ApplyTask
 * @see BookingHandler
 */
public abstract class GroupBookingRequest {

    /**
     * @brief Package-private constructor for internal concrete implementations.
     * @note Package-private: instances are created exclusively via `success` and `failure`.
     */
    GroupBookingRequest() {
    }

    /**
     * @brief Creates a successful request for an entire recurring booking group.
     *
     * @param group   Recurring series whose occurrences are all conflict-free.
     * @param onApply Deferred action registering the group and all its occurrences.
     * @return Non-null `GroupBookingRequest` with `success() == true`.
     *
     * @pre `group != null` and `onApply != null`.
     * @post The returned request satisfies `success() == true`.
     */
    public static @NotNull GroupBookingRequest success(@NotNull BookingGroup group, @NotNull ApplyTask onApply) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Creates a failed request aggregating all conflicting occurrences of a series (FI3.13, FI3.14).
     *
     * @param failures Non-empty list of failed single-occurrence `BookingRequest`s.
     * @return Non-null `GroupBookingRequest` with `success() == false`.
     *
     * @pre `failures != null`, `!failures.isEmpty()`, and every element `r` in
     *      `failures` satisfies `r != null && !r.success()`.
     * @post The returned request satisfies `success() == false` and
     *       `getFailedRequests()` returns an unmodifiable view of `failures`.
     *
     * @throws IllegalArgumentException If `failures` is empty or contains a successful request.
     */
    public static @NotNull GroupBookingRequest failure(@NotNull List<BookingRequest> failures) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Indicates whether all occurrences of the recurring series are conflict-free.
     *
     * @return `true` if the series can be applied atomically, `false` if one or
     *         more occurrences conflicted.
     */
    public abstract boolean success();

    /**
     * @brief Applies the validated recurring series and executes its wrapped `ApplyTask` (FI5.2, FI5.5).
     *
     * @pre `success() == true`.
     * @post The `BookingGroup` and all its occurrences are registered (and
     *       persisted if wrapped by `Archive`).
     *
     * @throws UnsupportedOperationException If `success() == false`.
     * @throws IOException                   If the underlying persistence operation fails (FI5.5).
     */
    public abstract void apply() throws IOException;

    /**
     * @brief Returns an unmodifiable collection of all occurrences to be registered for the series.
     *
     * @return Non-null unmodifiable collection of `Booking` occurrences.
     *
     * @pre `success() == true`.
     * @throws UnsupportedOperationException If `success() == false`.
     */
    public abstract @NotNull Collection<Booking> getAddedBookings();

    /**
     * @brief Returns the complete list of single-occurrence requests that failed (FI3.13, FI3.18).
     *
     * @return Non-null, non-empty unmodifiable list of failed `BookingRequest`s.
     *
     * @pre `success() == false`.
     * @throws UnsupportedOperationException If `success() == true`.
     */
    public abstract @NotNull List<BookingRequest> getFailedRequests();
}

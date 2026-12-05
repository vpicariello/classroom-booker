package com.github.vpicariello.model.booking;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * @brief Result of requesting the insertion of a single `Booking` (FI3.11-FI3.13, UC12, UC14).
 *
 * Implements a two-step Command-like workflow: when created via `success(...)`
 * or `failure(...)`, the conflict check has already been performed without
 * mutating the archive. Calling `success()` is sufficient to determine which
 * operations are legal:
 * - if `success() == true`, the caller may confirm the booking via `apply()`
 *   and retrieve it via `getAddedBooking()`;
 * - if `success() == false`, the caller may inspect `getAddedBooking()`,
 *   `getCollision()`, `getCollisionType()`, `getBefore()`, and `getAfter()`.
 *
 * Kept intentionally separate from `GroupBookingRequest` so that `success()`
 * unambiguously determines the callable contract without type ambiguity.
 *
 * @par Invariant
 * Every instance is immutable in its outcome: `success()` never changes over
 * the object's lifetime; `getAddedBooking()` is always non-null.
 *
 * @author Francesco
 * @see GroupBookingRequest
 * @see ApplyTask
 * @see CollisionType
 * @see BookingHandler
 */
public abstract class BookingRequest {

    /**
     * @brief Package-private constructor for internal concrete implementations.
     * @note Package-private: instances are created exclusively via `success` and `failure`.
     */
    BookingRequest() {
    }

    /**
     * @brief Creates a successful request for a single booking.
     *
     * @param booking Booking validated for insertion.
     * @param onApply Deferred action executed when `apply()` is called.
     * @return Non-null `BookingRequest` with `success() == true`.
     *
     * @pre `booking != null` and `onApply != null`.
     * @post The returned request satisfies `success() == true` and
     *       `getAddedBooking() == booking`.
     */
    public static @NotNull BookingRequest success(@NotNull Booking booking, @NotNull ApplyTask onApply) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Creates a failed request reporting a conflict for a single booking (FI3.13).
     *
     * @param booking   Booking whose insertion was rejected.
     * @param before    Existing booking immediately preceding `booking` in chronological order, or `null` if none.
     * @param after     Existing booking immediately following `booking` in chronological order, or `null` if none.
     * @param collision Existing booking that overlapped with `booking`.
     * @param type      Type of conflict (`CLASSROOM`, `PROFESSOR`, or `BOTH`).
     * @return Non-null `BookingRequest` with `success() == false`.
     *
     * @pre `booking != null`, `collision != null`, and `type != null`.
     * @post The returned request satisfies `success() == false`,
     *       `getAddedBooking() == booking`, `getCollision() == collision`, and
     *       `getCollisionType() == type`.
     */
    public static @NotNull BookingRequest failure(
            @NotNull Booking booking,
            @Nullable Booking before,
            @Nullable Booking after,
            @NotNull Booking collision,
            @NotNull CollisionType type
    ) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * @brief Indicates whether the booking request succeeded without conflicts.
     *
     * @return `true` if the booking can be applied, `false` if a conflict was detected.
     */
    public abstract boolean success();

    /**
     * @brief Applies the validated booking request and runs its wrapped `ApplyTask` (FI5.2, FI5.5).
     *
     * @pre `success() == true`.
     * @post The booking is registered (and persisted if wrapped by `Archive`).
     *
     * @throws UnsupportedOperationException If `success() == false`.
     * @throws IOException                   If the underlying persistence operation fails (FI5.5).
     */
    public abstract void apply() throws IOException;

    /**
     * @brief Returns the booking that was requested for insertion.
     *
     * Available on both successful and failed requests.
     *
     * @return Non-null requested `Booking`.
     */
    public abstract @NotNull Booking getAddedBooking();

    /**
     * @brief Returns the existing booking that collided with the requested booking (FI3.13).
     *
     * @return Non-null colliding `Booking`.
     *
     * @pre `success() == false`.
     * @throws UnsupportedOperationException If `success() == true`.
     */
    public abstract @NotNull Booking getCollision();

    /**
     * @brief Returns the type of collision that caused this request to fail (FI3.13, FI3.15-FI3.16).
     *
     * @return Non-null `CollisionType` (`CLASSROOM`, `PROFESSOR`, or `BOTH`).
     *
     * @pre `success() == false`.
     * @throws UnsupportedOperationException If `success() == true`.
     */
    public abstract @NotNull CollisionType getCollisionType();

    /**
     * @brief Returns the existing booking immediately preceding the requested booking, if any.
     *
     * Useful when searching for adjacent free time slots for conflict resolution (FI3.15-FI3.16).
     *
     * @return Preceding `Booking`, or `null` if no booking precedes it.
     *
     * @pre `success() == false`.
     * @throws UnsupportedOperationException If `success() == true`.
     */
    public abstract @Nullable Booking getBefore();

    /**
     * @brief Returns the existing booking immediately following the requested booking, if any.
     *
     * Useful when searching for adjacent free time slots for conflict resolution (FI3.15-FI3.16).
     *
     * @return Following `Booking`, or `null` if no booking follows it.
     *
     * @pre `success() == false`.
     * @throws UnsupportedOperationException If `success() == true`.
     */
    public abstract @Nullable Booking getAfter();
}

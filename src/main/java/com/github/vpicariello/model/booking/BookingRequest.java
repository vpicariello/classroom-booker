package com.github.vpicariello.model.booking;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * Result of requesting the insertion of a single `Booking` (FI3.11-FI3.13, UC12, UC14).
 * <p>
 * Implements a two-step Command-like workflow: when created via `success(...)`
 * or `failure(...)`, the conflict check has already been performed without
 * mutating the archive. Calling `success()` is sufficient to determine which
 * operations are legal:
 * - if `success() == true`, the caller may confirm the booking via `apply()`
 * and retrieve it via `getAddedBooking()`;
 * - if `success() == false`, the caller may inspect `getAddedBooking()`,
 * `getClassroomCollision()`, `getProfessorCollision()`.
 * <p>
 * Kept intentionally separate from `GroupBookingRequest` so that `success()`
 * unambiguously determines the callable contract without type ambiguity.
 *
 * @author Francesco
 * @par Invariant
 * Every instance is immutable in its outcome: `success()` never changes over
 * the object's lifetime; `getAddedBooking()` is always non-null.
 * @see GroupBookingRequest
 * @see ApplyTask
 * @see BookingHandler
 */
public abstract class BookingRequest {

    /**
     * Private constructor for internal concrete implementations.
     *
     * @note Package-private: instances are created exclusively via `success` and `failure`.
     */
    private BookingRequest() {
    }

    /**
     * Creates a successful request for a single booking.
     *
     * @param booking Booking validated for insertion.
     * @param onApply Deferred action executed when {@link apply()} is called.
     * @return Non-null {@link BookingRequest} with `{@link success()} == {@code true}`.
     * @pre `booking != null` and `onApply != null`.
     * @post The returned request satisfies `success() == true` and
     * `getAddedBooking() == booking`.
     */
    public static @NotNull BookingRequest success(@NotNull Booking booking, @NotNull ApplyTask onApply) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * Creates a failed request reporting a conflict for a single booking (FI3.13).
     *
     * @param addedBooking       Booking whose insertion was rejected.
     * @param classroomCollision A collision that happened because the classroom is booked,
     *                           or null if there is no classroom collision.
     * @param professorCollision Existing booking immediately following `booking` in chronological order,
     *                           or `null` if there is no professor collision.
     * @return Non-null `BookingRequest` with `success() == false`.
     * @pre `booking != null`, `classroomCollision != null || professorCollision != null`.
     * @post The returned request satisfies `success() == false`,
     * `getAddedBooking() == booking`, `getClassroomCollision() == classroom collision` and
     * `getClassroomCollision() == classroom collision`
     */
    public static @NotNull BookingRequest failure(
            @NotNull Booking addedBooking,
            @Nullable Collision classroomCollision,
            @Nullable Collision professorCollision
    ) {
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * Indicates whether the booking request succeeded without conflicts.
     *
     * @return `true` if the booking can be applied, `false` if a conflict was detected.
     */
    public abstract boolean success();

    /**
     * Applies the validated booking request and runs its wrapped `ApplyTask` (FI5.2, FI5.5).
     *
     * @throws UnsupportedOperationException If `success() == false`.
     * @throws IOException                   If the underlying persistence operation fails (FI5.5).
     * @pre `success() == true`.
     * @post The booking is registered (and persisted if wrapped by `Archive`).
     */
    public abstract void apply() throws IOException;

    /**
     * Returns the booking that was requested for insertion.
     * <p>
     * Available on both successful and failed requests.
     *
     * @return Non-null requested `Booking`.
     */
    public abstract @NotNull Booking getAddedBooking();

    /**
     * Returns the classroom collision that happened when requesting the booking (FI3.13).
     *
     * @return the collision, {@code null} if it did not collide.
     * @throws UnsupportedOperationException If `success() == true`.
     * @pre `success() == false`.
     */
    public abstract @Nullable Collision getClassroomCollision();

    /**
     * Returns the professor collision that happened when requesting the booking (FI3.13).
     *
     * @return the collision, {@code null} if it did not collide.
     * @throws UnsupportedOperationException If `success() == true`.
     * @pre `success() == false`.
     */
    public abstract @Nullable Collision getProfessorCollision();

}

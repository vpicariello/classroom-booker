package com.github.vpicariello.model.booking;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * Result of requesting the insertion of a single {@code Booking} (FI3.11-FI3.13, UC12, UC14).
 * <p>
 * Implements a two-step Command-like workflow: when created via {@code success(...)}
 * or {@code failure(...)}, the conflict check has already been performed without
 * mutating the archive. Calling {@code success()} is sufficient to determine which
 * operations are legal:
 * - if {@code success() == true}, the caller may confirm the booking via {@code apply()}
 * and retrieve it via {@code getAddedBooking()};
 * - if {@code success() == false}, the caller may inspect {@code getAddedBooking()},
 * {@code getClassroomCollision()}, {@code getProfessorCollision()}.
 * <p>
 * Kept intentionally separate from {@code GroupBookingRequest} so that {@code success()}
 * unambiguously determines the callable contract without type ambiguity.
 *
 * @author Francesco
 * @par Invariant
 * Every instance is immutable in its outcome: {@code success()} never changes over
 * the object's lifetime; {@code getAddedBooking()} is always non-null.
 * @see GroupBookingRequest
 * @see ApplyTask
 * @see BookingHandler
 */
public abstract class BookingRequest {

    /**
     * Private constructor for internal concrete implementations.
     *
     * @note Package-private: instances are created exclusively via {@code success} and {@code failure}.
     */
    private BookingRequest() {
    }

    /**
     * Creates a successful request for a single booking.
     *
     * @param booking Booking validated for insertion.
     * @param onApply Deferred action executed when {@code apply()} is called.
     * @return Non-null {@code BookingRequest} with {@code success() == true}.
     * @pre {@code booking != null} and {@code onApply != null}.
     * @post The returned request satisfies {@code success() == true} and
     * {@code getAddedBooking() == booking}.
     */
    public static @NotNull BookingRequest success(@NotNull Booking booking, @NotNull ApplyTask onApply) {
        if (booking == null) {
            throw new IllegalArgumentException("booking must not be null.");
        }

        if (onApply == null) {
            throw new IllegalArgumentException("onApply must not be null.");
        }

        return new Success(booking, onApply);
    }

    /**
     * Creates a failed request reporting a conflict for a single booking (FI3.13).
     *
     * @param addedBooking       Booking whose insertion was rejected.
     * @param classroomCollision Collision detected on the classroom schedule,
     *                           or {@code null} if there is no classroom collision.
     * @param professorCollision Collision detected on the professor schedule,
     *                           or {@code null} if there is no professor collision.
     * @return Non-null {@code BookingRequest} with {@code success() == false}.
     * @pre {@code addedBooking != null} and
     * {@code classroomCollision != null || professorCollision != null}.
     * @post The returned request satisfies {@code success() == false},
     * {@code getAddedBooking() == addedBooking},
     * {@code getClassroomCollision() == classroomCollision}, and
     * {@code getProfessorCollision() == professorCollision}.
     */
    public static @NotNull BookingRequest failure(
            @NotNull Booking addedBooking,
            @Nullable Collision classroomCollision,
            @Nullable Collision professorCollision
    ) {
        if (addedBooking == null) {
            throw new IllegalArgumentException("addedBooking must not be null.");
        }

        if (classroomCollision == null && professorCollision == null) {
            throw new IllegalArgumentException("At least one between classroomCollision and professorCollision must be not null.");
        }

        return new Failure(addedBooking, classroomCollision, professorCollision);
    }

    /**
     * Indicates whether the booking request succeeded without conflicts.
     *
     * @return {@code true} if the booking can be applied, {@code false} if a conflict was detected.
     */
    public abstract boolean success();

    /**
     * Applies the validated booking request and runs its wrapped {@code ApplyTask} (FI5.2, FI5.5).
     *
     * @throws UnsupportedOperationException If {@code success() == false}.
     * @throws IOException                   If the underlying persistence operation fails (FI5.5).
     * @pre {@code success() == true}.
     * @post The booking is registered (and persisted if wrapped by {@code Archive}).
     */
    public abstract void apply() throws IOException;

    /**
     * Returns the booking that was requested for insertion.
     * <p>
     * Available on both successful and failed requests.
     *
     * @return Non-null requested {@code Booking}.
     */
    public abstract @NotNull Booking getAddedBooking();

    /**
     * Returns the classroom collision that happened when requesting the booking (FI3.13).
     *
     * @return the collision, {@code null} if it did not collide.
     * @throws UnsupportedOperationException If {@code success() == true}.
     * @pre {@code success() == false}.
     */
    public abstract @Nullable Collision getClassroomCollision();

    /**
     * Returns the professor collision that happened when requesting the booking (FI3.13).
     *
     * @return the collision, {@code null} if it did not collide.
     * @throws UnsupportedOperationException If {@code success() == true}.
     * @pre {@code success() == false}.
     */
    public abstract @Nullable Collision getProfessorCollision();

    /**
     * Concrete implementation representing a conflict-free booking request.
     */
    private static final class Success extends BookingRequest {

        private final Booking booking;
        private final ApplyTask onApply;

        private Success(@NotNull Booking booking, @NotNull ApplyTask onApply) {
            this.booking = booking;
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
        public @NotNull Booking getAddedBooking() {
            return booking;
        }

        @Override
        public @Nullable Collision getClassroomCollision() {
            throw new UnsupportedOperationException("Successful booking request has no classroom collision.");
        }

        @Override
        public @Nullable Collision getProfessorCollision() {
            throw new UnsupportedOperationException("Successful booking request has no professor collision.");
        }
    }

    /**
     * Concrete implementation representing a rejected booking request with conflict details.
     */
    private static final class Failure extends BookingRequest {

        private final Booking addedBooking;
        private final Collision classroomCollision;
        private final Collision professorCollision;

        private Failure(
                @NotNull Booking addedBooking,
                @Nullable Collision classroomCollision,
                @Nullable Collision professorCollision
        ) {
            this.addedBooking = addedBooking;
            this.classroomCollision = classroomCollision;
            this.professorCollision = professorCollision;
        }

        @Override
        public boolean success() {
            return false;
        }

        @Override
        public void apply() {
            throw new UnsupportedOperationException("Cannot apply a failed booking request.");
        }

        @Override
        public @NotNull Booking getAddedBooking() {
            return addedBooking;
        }

        @Override
        public @Nullable Collision getClassroomCollision() {
            return classroomCollision;
        }

        @Override
        public @Nullable Collision getProfessorCollision() {
            return professorCollision;
        }
    }
}

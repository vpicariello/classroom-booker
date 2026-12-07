package com.github.vpicariello.model.booking;

import java.io.IOException;

/**
 * Functional interface representing the deferred confirmation action of a successful booking request (FI5.2, FI5.5).
 *
 * Encapsulates the command executed when a caller confirms a valid
 * {@code BookingRequest} or {@code GroupBookingRequest} via {@code apply()}, allowing layers such
 * as {@code BookingList}, {@code BookingHandler}, and {@code Archive} to compose registration and
 * persistence atomically.
 *
 * @author Francesco
 * @see BookingRequest
 * @see GroupBookingRequest
 */
@FunctionalInterface
public interface ApplyTask {

    /**
     * Executes the deferred booking registration and optional persistence step.
     *
     * @post If the operation succeeds, all wrapped state updates and persistence
     *       steps have been applied; if an {@code IOException} is thrown, the caller
     *       or wrapper restores the previous consistent state (FI5.5).
     *
     * @throws IOException If persisting the updated archive to storage fails (FI5.5).
     */
    void apply() throws IOException;
}

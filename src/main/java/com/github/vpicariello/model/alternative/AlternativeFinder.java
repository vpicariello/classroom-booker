package com.github.vpicariello.model.alternative;

import com.github.vpicariello.model.booking.BookingRequest;
import java.util.Optional;

/**
 * @brief Strategy interface for finding a single valid alternative to a
 * conflicting series occurrence (FI3.15-FI3.17, FI3.20).
 *
 * Implementations evaluate a single failed occurrence without modifying the
 * archive and return at most one replacement according to the implemented
 * strategy.
 *
 * @author Flavia
 * @see Alternative
 * @see NoOpAlternativeFinder
 * @see BookingRequest
 */
public interface AlternativeFinder {

    /**
     * @brief Finds the single best valid alternative for a failed occurrence
     * (FI3.15-FI3.17).
     *
     * Invoked once per failed occurrence of a recurring series (UC15). Returns
     * `Optional.empty()` if no valid replacement exists for this occurrence
     * (FI3.20).
     *
     * @param failedRequest Failed booking request for a single series
     * occurrence.
     * @pre `failedRequest != null` and `!failedRequest.success()`.
     * @post The archive state is unchanged; the returned `Optional` is non-null
     * and, if present, its `Alternative` has `getProposal().success() == true`.
     * @return `Optional` containing the proposed `Alternative`, or
     * `Optional.empty()` if none is available.
     */
    Optional<Alternative> findAlternative(BookingRequest failedRequest);
}
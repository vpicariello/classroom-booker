package com.github.vpicariello.model.alternative;

import com.github.vpicariello.model.booking.BookingRequest;
import java.util.Optional;

/**
 * @brief Default implementation of `AlternativeFinder` that proposes no
 * alternatives.
 *
 * Always returns `Optional.empty()`, leaving conflicting series to be rejected
 * according to FI3.14 (UC13).
 *
 * @author Flavia
 * @see AlternativeFinder
 */
public class NoOpAlternativeFinder implements AlternativeFinder {

    /**
     * @brief Creates a new no-operation alternative finder.
     */
    public NoOpAlternativeFinder() {

    }

    /**
     * @brief Always returns `Optional.empty()` without searching for
     * alternatives.
     * @param failedRequest Failed booking request for a single series
     * occurrence.
     * @pre `failedRequest != null` and `!failedRequest.success()`.
     * @post The archive state is unchanged; always returns `Optional.empty()`.
     * @return Always `Optional.empty()`.
     */
    @Override
    public Optional<Alternative> findAlternative(BookingRequest failedRequest) {
        //Defensive fail-fast checks for the @pre contract.
        if (failedRequest == null || failedRequest.success()) {
            throw new IllegalArgumentException();
        }
        return Optional.empty();
    }
}

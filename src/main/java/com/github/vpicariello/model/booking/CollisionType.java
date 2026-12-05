package com.github.vpicariello.model.booking;

/**
 * @brief Enumeration of conflict types detected when a booking request fails (FI3.11-FI3.13, FI3.15-FI3.16).
 *
 * Distinguishes whether an attempted booking overlaps an existing booking on
 * the requested classroom, on the requested professor, or simultaneously on
 * both resources.
 *
 * @author Francesco
 * @see BookingRequest
 * @see BookingHandler
 */
public enum CollisionType {

    /**
     * @brief Overlap on the requested classroom (FI3.11, FI3.15).
     */
    CLASSROOM,

    /**
     * @brief Overlap on the requested professor (FI3.12, FI3.16).
     */
    PROFESSOR,

    /**
     * @brief Simultaneous overlap on both the requested classroom and professor (FI3.16).
     */
    BOTH
}

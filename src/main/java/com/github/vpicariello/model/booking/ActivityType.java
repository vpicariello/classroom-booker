package com.github.vpicariello.model.booking;

/**
 * @brief Enumeration of admitted activity types for a booking (ED1.5, IU4).
 *
 * Represents the closed set of activity categories that can be associated with
 * a single booking or a recurring booking series: lesson ("Lezione"), exam
 * ("Esame"), seminar ("Seminario"), or other ("Altro").
 *
 * @author Francesco
 * @see Booking
 * @see SingleBooking
 * @see BookingGroup
 */
public enum ActivityType {

    /**
     * @brief Regular teaching lesson ("Lezione").
     */
    LESSON,

    /**
     * @brief Exam session ("Esame").
     */
    EXAM,

    /**
     * @brief Seminar or talk ("Seminario").
     */
    SEMINAR,

    /**
     * @brief Any other activity not covered by the standard categories ("Altro").
     */
    OTHER
}

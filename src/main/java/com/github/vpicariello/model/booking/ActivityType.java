package com.github.vpicariello.model.booking;

/**
 * Enumeration of admitted activity types for a booking (ED1.5, IU4).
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
     * Regular teaching lesson ("Lezione").
     */
    LESSON,

    /**
     * Exam session ("Esame").
     */
    EXAM,

    /**
     * Seminar or talk ("Seminario").
     */
    SEMINAR,

    /**
     * Any other activity not covered by the standard categories ("Altro").
     */
    OTHER
}

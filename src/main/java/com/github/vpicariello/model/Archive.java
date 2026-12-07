/**
 * @file Archive.java
 * Facade of the domain model coordinating entities, bookings, settings and file persistence.
 */
package com.github.vpicariello.model;

import com.github.vpicariello.model.alternative.AlternativeFinder;
import com.github.vpicariello.model.alternative.NoOpAlternativeFinder;
import com.github.vpicariello.model.booking.BookingHandler;
import com.github.vpicariello.model.classroom.ClassroomRegistry;
import com.github.vpicariello.model.professor.ProfessorRegistry;

import java.time.Clock;

/**
 * Facade for the model layer.
 * <p>
 * Exposes operations on bookings, classrooms, professors and settings to the controllers,
 * coordinating cross-module rules and file persistence with rollback on save errors (FI5.5).
 *
 * @invariant `clock`, `bookingHandler`, `classroomRegistry`, `professorRegistry`,
 *            `alternativeFinder` and `settings` are never `null`.
 *
 * @see BookingHandler
 * @see ClassroomRegistry
 * @see ProfessorRegistry
 * @see Settings
 */
public class Archive {

    /** Default folder for local archive files. */
    public static final String ARCHIVE_FOLDER = "archive";

    /** Clock used for current-time checks and tests. */
    private final Clock clock;

    /** Handler managing bookings, conflicts and recurring series. */
    private final BookingHandler bookingHandler;

    /** Registry of classrooms. */
    private final ClassroomRegistry classroomRegistry;

    /** Registry of professors. */
    private final ProfessorRegistry professorRegistry;

    /** Strategy for proposing booking alternatives. */
    private final AlternativeFinder alternativeFinder;

    /** Application settings (email domain). */
    private final Settings settings;

    /**
     * Creates an archive with the system clock and `NoOpAlternativeFinder`.
     */
    public Archive() {
        this(Clock.systemDefaultZone(), new NoOpAlternativeFinder());
    }

    /**
     * Creates an archive with a custom clock and `NoOpAlternativeFinder`.
     *
     * @param clock Clock used for time-dependent checks.
     * @pre `clock != null`.
     */
    public Archive(Clock clock) {
        this(clock, new NoOpAlternativeFinder());
    }

    /**
     * Creates an archive with a custom clock and alternative finder.
     *
     * @param clock             Clock used for time-dependent checks.
     * @param alternativeFinder Strategy used to propose alternatives on conflict.
     * @pre `clock != null` and `alternativeFinder != null`.
     */
    public Archive(Clock clock, AlternativeFinder alternativeFinder) {
        this.clock = clock;
        this.alternativeFinder = alternativeFinder;
        this.classroomRegistry = new ClassroomRegistry();
        this.professorRegistry = new ProfessorRegistry();
        this.bookingHandler = new BookingHandler(clock);
        this.settings = new Settings();
    }

    /**
     * Returns the clock used by this archive.
     * @return The `Clock` instance.
     */
    public Clock getClock() {
        return clock;
    }
}

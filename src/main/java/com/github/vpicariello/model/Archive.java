/**
 * @file Archive.java
 * Facade of the domain model coordinating entities, bookings, settings and file persistence.
 */
package com.github.vpicariello.model;

import com.github.vpicariello.model.alternative.AlternativeFinder;
import com.github.vpicariello.model.alternative.StandardAlternativeFinder;
import com.github.vpicariello.model.booking.*;
import com.github.vpicariello.model.classroom.Building;
import com.github.vpicariello.model.classroom.ClassroomFileStorage;
import com.github.vpicariello.model.classroom.ClassroomRegistry;
import com.github.vpicariello.model.professor.ProfessorFileStorage;
import com.github.vpicariello.model.professor.ProfessorRegistry;
import com.github.vpicariello.model.professor.InvalidEmailFormatException;
import com.github.vpicariello.model.professor.Professor;
import com.github.vpicariello.model.classroom.Classroom;
import com.github.vpicariello.model.filter.Filter;
import com.github.vpicariello.model.alternative.Alternative;
import com.github.vpicariello.model.settings.Settings;
import com.github.vpicariello.model.settings.SettingsFileStorage;
import com.github.vpicariello.model.time.BookingTimeInterval;
import com.github.vpicariello.persistence.PersistentFileStorage;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.*;
import java.util.function.Predicate;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Facade for the model layer.
 * <p>
 * Exposes operations on bookings, classrooms, professors and settings to the controllers,
 * coordinating cross-module rules and file persistence with rollback on save errors (FI5.5).
 *
 * @par Invariant
 * `clock`, `bookingHandler`, `classroomRegistry`, `professorRegistry`,
 *            `alternativeFinder` and `settings` are never `null`.
 *
 * @see BookingHandler
 * @see ClassroomRegistry
 * @see ProfessorRegistry
 * @see Settings
 */
public class Archive {

    /**
     * @brief Identifies each persistent storage managed by {@link Archive} (FI5.1, FI5.4, UC19).
     */
    public enum StorageType {
        /** Professors registry storage (`professors.bin`). */
        PROFESSORS("professors.bin"),
        /** Classrooms registry storage (`classrooms.bin`). */
        CLASSROOMS("classrooms.bin"),
        /** Bookings and recurring series storage (`bookings.bin`). */
        BOOKINGS("bookings.bin"),
        /** Application configuration storage (`settings.txt`). */
        SETTINGS("settings.txt");

        private final String fileName;

        StorageType(String fileName) {
            this.fileName = fileName;
        }

        /**
         * @brief Returns the file name associated with this storage type.
         * @return File name relative to the archive folder.
         */
        public @NotNull String getFileName() {
            return fileName;
        }
    }

    /**
     * @brief Represents a storage that failed to load during startup (FI5.4, FI5.9, UC19).
     */
    public static final class FailedLoad {

        private final StorageType storageType;
        private final IOException exception;

        /**
         * @brief Creates a load failure descriptor.
         * @param storageType Storage that failed to load.
         * @param exception   Cause of the load failure.
         * @pre {@code storageType != null && exception != null}.
         */
        public FailedLoad(@NotNull StorageType storageType, @NotNull IOException exception) {
            if (storageType == null) {
                throw new IllegalArgumentException("storageType cannot be null");
            }

            if (exception == null) {
                throw new IllegalArgumentException("exception cannot be null");
            }

            this.storageType = storageType;
            this.exception = exception;
        }

        /**
         * @brief Returns the storage type that failed to load.
         * @return Non-null {@link StorageType}.
         */
        public @NotNull StorageType getStorageType() {
            return storageType;
        }

        /**
         * @brief Returns the {@link IOException} encountered during loading.
         * @return Non-null {@link IOException}.
         */
        public @NotNull IOException getException() {
            return exception;
        }

        /**
         * @brief Returns {@code true} if the failure was caused by a missing file.
         * @return {@code true} when {@code exception} is a {@link FileNotFoundException}.
         */
        public boolean isMissingFile() {
            return exception instanceof FileNotFoundException;
        }
    }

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

    // Storages
    private final ClassroomFileStorage classroomStorage;
    private final ProfessorFileStorage professorStorage;
    private final BookingFileStorage bookingStorage;
    private final SettingsFileStorage settingsStorage;

    /**
     * Creates an archive with the system clock and `StandardAlternativeFinder`.
     */
    public Archive() {
        this(Clock.systemDefaultZone());
    }

    /**
     * Creates an archive with a custom clock and `StandardAlternativeFinder`.
     *
     * @param clock Clock used for time-dependent checks.
     * @pre `clock != null`.
     */
    public Archive(Clock clock) {
        this(clock, null, true, new File(ARCHIVE_FOLDER));
    }

    /**
     * Creates an archive with a custom clock and alternative finder.
     *
     * @param clock             Clock used for time-dependent checks.
     * @param alternativeFinder Strategy used to propose alternatives on conflict.
     * @pre `clock != null` and `alternativeFinder != null`.
     */
    public Archive(Clock clock, AlternativeFinder alternativeFinder) {
        this(clock, alternativeFinder, false, new File(ARCHIVE_FOLDER));
    }

    /**
     * Creates an archive with a custom clock, `StandardAlternativeFinder`, and storage folder.
     *
     * @param clock         Clock used for time-dependent checks.
     * @param archiveFolder Directory containing archive and settings files.
     * @pre `clock != null && archiveFolder != null`.
     */
    public Archive(@NotNull Clock clock, @NotNull File archiveFolder) {
        this(clock, null, true, archiveFolder);
    }

    //Shared internal constructor initializing registries and handler before creating StandardAlternativeFinder when useDefaultFinder is true.
    private Archive(Clock clock, AlternativeFinder alternativeFinder, boolean useDefaultFinder, File archiveFolder) {
        if (clock == null) {
            throw new IllegalArgumentException("clock cannot be null");
        }
        if (!useDefaultFinder && alternativeFinder == null) {
            throw new IllegalArgumentException("alternativeFinder cannot be null");
        }
        if (archiveFolder == null) {
            throw new IllegalArgumentException("archiveFolder cannot be null");
        }
        this.clock = clock;
        this.classroomRegistry = new ClassroomRegistry();
        this.professorRegistry = new ProfessorRegistry();
        this.bookingHandler = new BookingHandler(clock);
        this.settings = new Settings();
        this.alternativeFinder = useDefaultFinder
                ? new StandardAlternativeFinder(this.bookingHandler, this.classroomRegistry, this.clock)
                : alternativeFinder;

        this.classroomStorage = new ClassroomFileStorage(classroomRegistry, new File(archiveFolder, StorageType.CLASSROOMS.getFileName()));
        this.professorStorage = new ProfessorFileStorage(professorRegistry, new File(archiveFolder, StorageType.PROFESSORS.getFileName()));
        this.bookingStorage = new BookingFileStorage(bookingHandler, new File(archiveFolder, StorageType.BOOKINGS.getFileName()));
        this.settingsStorage = new SettingsFileStorage(settings, new File(archiveFolder, StorageType.SETTINGS.getFileName()));
    }

    /**
     * Returns the clock used by this archive.
     * @return The `Clock` instance.
     */
    public Clock getClock() {
        return clock;
    }

    /**
     * Returns an active classroom by its code.
     *
     * @param classroomId Classroom code.
     * @return The classroom, or `null` if not found or deleted.
     * @pre `classroomId != null`.
     */
    public Classroom getClassroom(String classroomId) {
        return getClassroom(classroomId, false);
    }

    /**
     * Returns a classroom by its code, optionally including logically deleted ones (FI4.11).
     *
     * @param classroomId  Classroom code.
     * @param allowDeleted `true` to include logically deleted classrooms.
     * @return The classroom, or `null` if not found.
     * @pre `classroomId != null`.
     */
    public Classroom getClassroom(String classroomId, boolean allowDeleted) {
        if (classroomId == null) {
            throw new IllegalArgumentException("classroomId cannot be null");
        }
        return classroomRegistry.getClassroom(classroomId, allowDeleted);
    }

    /**
     * Registers a new classroom and saves the classrooms file.
     *
     * @param classroom Classroom to add.
     * @pre `classroom != null` and its code is not already in use.
     * @post Classroom is registered and saved, or rolled back on error (FI5.5).
     * @throws IllegalStateException If the code is already registered.
     * @throws IOException           If saving fails.
     */
    public void addClassroom(Classroom classroom) throws IOException {
        if (classroom == null) {
            throw new IllegalArgumentException("classroom cannot be null");
        }
        classroomRegistry.addClassroom(classroom);
        try {
            saveClassrooms();
        } catch (IOException e) {
            classroomRegistry.removeClassroom(classroom.getId(), true);
            throw e;
        }
    }

    /**
     * Updates an existing classroom and saves the classrooms file.
     *
     * @param classroom Updated classroom.
     * @pre `classroom != null` and exists as an active classroom.
     * @post Changes are saved, or rolled back on error (FI5.5).
     * @throws IllegalArgumentException If the classroom does not exist.
     * @throws IOException              If saving fails.
     */
    public void updateClassroom(Classroom classroom) throws IOException {
        if (classroom == null) {
            throw new IllegalArgumentException("classroom cannot be null");
        }
        Classroom existing = classroomRegistry.getClassroom(classroom.getId(), false);
        if (existing == null) {
            throw new IllegalArgumentException("Active classroom not found: " + classroom.getId());
        }
        String oldName = existing.getName();
        Building oldBuilding = existing.getBuilding();
        int oldFloor = existing.getFloor();
        int oldCapacity = existing.getCapacity();

        existing.setName(classroom.getName());
        existing.setBuilding(classroom.getBuilding());
        existing.setFloor(classroom.getFloor());
        existing.setCapacity(classroom.getCapacity());

        try {
            saveClassrooms();
        } catch (IOException e) {
            existing.setName(oldName);
            existing.setBuilding(oldBuilding);
            existing.setFloor(oldFloor);
            existing.setCapacity(oldCapacity);
            throw e;
        }
    }

    /**
     * Deletes a classroom and its future bookings (UC3).
     *
     * Marks it logically deleted if past bookings exist (FI4.11), otherwise removes it permanently.
     *
     * @param classroomId Code of the classroom to delete.
     * @return `true` if the classroom existed and was deleted, `false` otherwise.
     * @pre `classroomId != null`.
     * @post Future bookings are removed and both files are saved, or rolled back on error (FI5.5).
     * @throws IOException If saving fails.
     */
    public boolean deleteClassroom(String classroomId) throws IOException {
        if (classroomId == null) {
            throw new IllegalArgumentException("classroomId cannot be null");
        }
        Classroom existing = classroomRegistry.getClassroom(classroomId, false);
        if (existing == null) {
            return false;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        List<Booking> futureBookings = new ArrayList<>();
        for (Booking b : bookingHandler.findBookings(classroomId, null, null, null)) {
            if (isFuture(b, now)) {
                futureBookings.add(b);
            }
        }

        bookingHandler.removeFutureBookings(classroomId);
        boolean hasPast = bookingHandler.hasPastBookings(classroomId);
        classroomRegistry.removeClassroom(classroomId, !hasPast);

        try {
            bulkSave(Arrays.asList(classroomStorage, bookingStorage));
        } catch (IOException e) {
            if (hasPast) {
                classroomRegistry.restoreClassroom(classroomId);
            } else {
                classroomRegistry.addClassroom(existing);
            }
            for (Booking b : futureBookings) {
                restoreBooking(b);
            }
            throw e;
        }
        return true;
    }

    /**
     * Searches active classrooms matching `input` and an optional filter.
     *
     * @param input  Search text (code or name).
     * @param filter Optional filter, or `null`.
     * @return Iterator over matching classrooms.
     * @pre `input != null`.
     */
    public Iterator<Classroom> findClassroom(String input, Filter<Classroom> filter) {
        if (input == null) {
            throw new IllegalArgumentException("input cannot be null");
        }
        return classroomRegistry.allMatching(input, filter);
    }

    /**
     * Returns an active professor by email.
     *
     * @param email Professor email.
     * @return The professor, or `null` if not found or deleted.
     * @pre `email != null`.
     */
    public Professor getProfessor(String email) {
        return getProfessor(email, false);
    }

    /**
     * Returns a professor by email, optionally including logically deleted ones (FI4.11).
     *
     * @param email        Professor email.
     * @param allowDeleted `true` to include logically deleted professors.
     * @return The professor, or `null` if not found.
     * @pre `email != null`.
     */
    public Professor getProfessor(String email, boolean allowDeleted) {
        if (email == null) {
            throw new IllegalArgumentException("email cannot be null");
        }
        return professorRegistry.getProfessor(email, allowDeleted);
    }

    /**
     * Registers a new professor after checking the configured email domain and saves.
     *
     * @param professor Professor to add.
     * @pre `professor != null`, email matches `settings` domain and is not already registered.
     * @post Professor is registered and saved, or rolled back on error (FI5.5).
     * @throws IllegalStateException If the email is already registered.
     * @throws IOException           If saving fails.
     */
    public void addProfessor(Professor professor) throws IOException, InvalidEmailFormatException {
        if (professor == null) {
            throw new IllegalArgumentException("professor cannot be null");
        }
        validateEmail(professor.getEmail());
        professorRegistry.addProfessor(professor);
        try {
            saveProfessors();
        } catch (IOException e) {
            professorRegistry.removeProfessor(professor.getEmail(), true);
            throw e;
        }
    }

    /**
     * Updates an existing professor and saves the professors file.
     *
     * @param professor Updated professor.
     * @pre `professor != null` and exists as an active professor.
     * @post Changes are saved, or rolled back on error (FI5.5).
     * @throws IllegalArgumentException If the professor does not exist.
     * @throws IOException              If saving fails.
     */
    public void updateProfessor(Professor professor) throws IOException {
        if (professor == null) {
            throw new IllegalArgumentException("professor cannot be null");
        }
        Professor existing = professorRegistry.getProfessor(professor.getEmail(), false);
        if (existing == null) {
            throw new IllegalArgumentException("Active professor not found: " + professor.getEmail());
        }
        String oldName = existing.getName();
        String oldSurname = existing.getSurname();

        professorRegistry.updateProfessor(professor.getEmail(), professor.getName(), professor.getSurname());
        try {
            saveProfessors();
        } catch (IOException e) {
            professorRegistry.updateProfessor(professor.getEmail(), oldName, oldSurname);
            throw e;
        }
    }

    /**
     * Deletes a professor and their future bookings (UC8).
     *
     * Marks them logically deleted if past bookings exist (FI4.11), otherwise removes them permanently.
     *
     * @param email Email of the professor to delete.
     * @return `true` if the professor existed and was deleted, `false` otherwise.
     * @pre `email != null`.
     * @post Future bookings are removed and both files are saved, or rolled back on error (FI5.5).
     * @throws IOException If saving fails.
     */
    public boolean deleteProfessor(String email) throws IOException {
        if (email == null) {
            throw new IllegalArgumentException("email cannot be null");
        }
        Professor existing = professorRegistry.getProfessor(email, false);
        if (existing == null) {
            return false;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        List<Booking> futureBookings = new ArrayList<>();
        boolean hasPast = false;
        for (Booking b : bookingHandler.findBookings(null, email, null, null)) {
            if (isFuture(b, now)) {
                futureBookings.add(b);
            } else {
                hasPast = true;
            }
        }

        bookingHandler.removeFutureBookingsByProfessor(email);
        professorRegistry.removeProfessor(email, !hasPast);

        try {
            bulkSave(Arrays.asList(professorStorage, bookingStorage));
        } catch (IOException e) {
            if (hasPast) {
                professorRegistry.restoreProfessor(email);
            } else {
                professorRegistry.addProfessor(existing);
            }
            for (Booking b : futureBookings) {
                restoreBooking(b);
            }
            throw e;
        }
        return true;
    }

    /**
     * Searches active professors matching `input`.
     *
     * @param input Search text (name, surname or email).
     * @return Iterator over matching professors.
     * @pre `input != null`.
     */
    public Iterator<Professor> findProfessor(String input) {
        return findProfessor(input, null);
    }

    /**
     * Searches active professors matching `input` and an optional filter.
     *
     * @param input  Search text (name, surname or email).
     * @param filter Optional filter, or `null`.
     * @return Iterator over matching professors.
     * @pre `input != null`.
     */
    public Iterator<Professor> findProfessor(String input, Filter<Professor> filter) {
        if (input == null) {
            throw new IllegalArgumentException("input cannot be null");
        }
        return professorRegistry.allMatching(input, filter);
    }

    /**
     * Checks if a single booking can be registered (UC12).
     *
     * Applying a successful request inserts the booking and saves to disk, rolling back on error (FI5.5).
     *
     * @param booking Booking to request.
     * @return Request containing the apply task or conflict details.
     * @pre `booking != null`.
     * @post State is not modified until `apply()` is called.
     */
    public BookingRequest requestBooking(Booking booking) {
        if (booking == null) {
            throw new IllegalArgumentException("booking cannot be null");
        }
        BookingRequest handlerRequest = bookingHandler.requestBooking(booking);
        if (!handlerRequest.success()) {
            return handlerRequest;
        }
        return BookingRequest.success(booking, () -> {
            handlerRequest.apply();
            try {
                saveBookings();
            } catch (IOException e) {
                bookingHandler.removeBooking(booking);
                throw e;
            }
        });
    }

    /**
     * Checks if a recurring booking group can be registered atomically (UC13, FI3.14).
     *
     * Returns all conflicts without inserting anything if any occurrence fails.
     *
     * @param group Recurring booking series to request.
     * @return Group request with the apply task or the list of failed occurrences.
     * @pre `group != null`.
     * @post No occurrence is inserted until `apply()` is called.
     */
    public GroupBookingRequest requestBooking(BookingGroup group) {
        if (group == null) {
            throw new IllegalArgumentException("group cannot be null");
        }
        GroupBookingRequest handlerRequest = bookingHandler.requestBooking(group);
        if (!handlerRequest.success()) {
            return handlerRequest;
        }
        return GroupBookingRequest.success(group, () -> {
            handlerRequest.apply();
            try {
                saveBookings();
            } catch (IOException e) {
                bookingHandler.removeBookingGroup(group);
                throw e;
            }
        });
    }

    /**
     * Finds alternative proposals for a failed booking request.
     *
     * @param failedRequest Failed request returned by `requestBooking`.
     * @return List of proposed alternatives (empty if none found).
     * @pre `failedRequest != null && !failedRequest.success()`.
     */
    public List<Alternative> findAlternatives(BookingRequest failedRequest) {
        if (failedRequest == null) {
            throw new IllegalArgumentException("failedRequest cannot be null");
        }
        if (failedRequest.success()) {
            throw new IllegalArgumentException("Cannot find alternatives for a successful request");
        }

        Optional<Alternative> alternative = alternativeFinder.findAlternative(failedRequest);
        if (alternative.isPresent()) {
            return Collections.singletonList(alternative.get());
        }
        return Collections.emptyList();
    }

    /**
     * Searches bookings matching an optional filter.
     *
     * @param filter Filter predicate, or `null` for all bookings.
     * @return Iterator over matching bookings.
     */
    public Iterator<Booking> findBookings(Filter<Booking> filter) {
        List<Booking> all = bookingHandler.findBookings(null, null, null, null);
        if (filter == null) {
            return all.iterator();
        }
        List<Booking> filtered = new ArrayList<>();
        for (Booking booking : all) {
            if (filter.matches(booking)) {
                filtered.add(booking);
            }
        }
        return Collections.unmodifiableList(filtered).iterator();
    }

    /**
     * Finds active classrooms free during `interval` with at least `minCapacity` seats.
     *
     * @param interval    Time interval to check.
     * @param minCapacity Minimum required capacity, or `null` if unspecified.
     * @return Active free classrooms sorted by code.
     * @pre `interval != null`; if `minCapacity != null`, `minCapacity > 0`.
     * @throws IllegalArgumentException If `minCapacity` is non-positive.
     */
    public List<Classroom> findAvailableClassrooms(BookingTimeInterval interval, Integer minCapacity) {
        if (interval == null) {
            throw new IllegalArgumentException("interval cannot be null");
        }
        if (minCapacity != null && minCapacity <= 0) {
            throw new IllegalArgumentException("minCapacity must be greater than zero: " + minCapacity);
        }

        List<Classroom> available = new ArrayList<>();
        for (Classroom classroom : classroomRegistry.getActiveClassrooms()) {
            if (minCapacity != null && classroom.getCapacity() < minCapacity) {
                continue;
            }
            if (bookingHandler.isClassroomAvailable(classroom.getId(), interval)) {
                available.add(classroom);
            }
        }
        return Collections.unmodifiableList(available);
    }

    /**
     * Counts future bookings for a classroom (used in UC3 confirmation).
     *
     * @param classroomId Classroom code.
     * @return Number of future bookings.
     * @pre `classroomId != null`.
     */
    public int countFutureBookingsForClassroom(String classroomId) {
        if (classroomId == null) {
            throw new IllegalArgumentException("classroomId cannot be null");
        }
        return bookingHandler.countFutureBookings(classroomId);
    }

    /**
     * Counts future bookings for a professor (used in UC8 confirmation).
     *
     * @param professorEmail Professor email.
     * @return Number of future bookings.
     * @pre `professorEmail != null`.
     */
    public int countFutureBookingsForProfessor(String professorEmail) {
        if (professorEmail == null) {
            throw new IllegalArgumentException("professorEmail cannot be null");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        int count = 0;
        for (Booking booking : bookingHandler.findBookings(null, professorEmail, null, null)) {
            if (isFuture(booking, now)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Removes a single booking and saves the bookings file.
     *
     * @param booking Booking to remove.
     * @pre `booking != null`.
     * @post Booking is removed and saved, or restored on error (FI5.5).
     * @throws IOException If saving fails.
     */
    public void removeBooking(Booking booking) throws IOException {
        if (booking == null) {
            throw new IllegalArgumentException("booking cannot be null");
        }
        boolean removed = bookingHandler.removeBooking(booking);
        if (!removed) {
            return;
        }
        try {
            saveBookings();
        } catch (IOException e) {
            restoreBooking(booking);
            throw e;
        }
    }

    /**
     * Removes an entire booking group and saves the bookings file.
     *
     * @param group Booking group to remove.
     * @pre `group != null`.
     * @post Group and its occurrences are removed and saved, or restored on error (FI5.5).
     * @throws IOException If saving fails.
     */
    public void removeBookingGroup(BookingGroup group) throws IOException {
        if (group == null) {
            throw new IllegalArgumentException("group cannot be null");
        }
        boolean removed = bookingHandler.removeBookingGroup(group);
        if (!removed) {
            return;
        }
        try {
            saveBookings();
        } catch (IOException e) {
            GroupBookingRequest restoreReq = bookingHandler.requestBooking(group);
            if (restoreReq.success()) {
                restoreReq.apply();
            }
            throw e;
        }
    }

    /**
     * Removes only future occurrences of a booking group and saves.
     *
     * @param group Booking group to trim.
     * @pre `group != null`.
     * @post Future occurrences are removed while past ones remain; rolled back on error (FI5.5).
     * @throws IOException If saving fails.
     */
    public void removeFutureBookings(BookingGroup group) throws IOException {
        if (group == null) {
            throw new IllegalArgumentException("group cannot be null");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        List<Booking> removedOccurrences = new ArrayList<>();
        List<Booking> occurrences = new ArrayList<>();
        for (Booking b : group.getBookings()) {
            occurrences.add(b);
        }
        for (Booking occurrence : occurrences) {
            if (isFuture(occurrence, now)) {
                if (bookingHandler.removeBooking(occurrence)) {
                    removedOccurrences.add(occurrence);
                }
            }
        }
        if (removedOccurrences.isEmpty()) {
            return;
        }
        try {
            saveBookings();
        } catch (IOException e) {
            for (Booking occurrence : removedOccurrences) {
                restoreBooking(occurrence);
            }
            throw e;
        }
    }

    /**
     * Returns the application settings object.
     * @return The `Settings` instance.
     */
    public Settings getSettings() {
        return settings;
    }

    /**
     * Returns the configured institutional email domain (default `"unisa.it"`).
     * @return Current email domain.
     */
    public String getEmailDomain() {
        return settings.getEmailDomain();
    }

    /**
     * Updates and saves the institutional email domain (UC20, FI5.7).
     *
     * @param emailDomain New email domain (without `@`).
     * @pre `emailDomain` is non-null and syntactically valid.
     * @post Domain is updated and saved, or restored on error (FI5.5).
     * @throws IllegalArgumentException If `emailDomain` is invalid.
     * @throws IOException              If saving fails.
     */
    public void setEmailDomain(String emailDomain) throws IOException {
        if (emailDomain == null || !settings.isEmailDomainFormatValid(emailDomain)) {
            throw new IllegalArgumentException("Invalid email domain: " + emailDomain);
        }
        String previousDomain = settings.getEmailDomain();
        settings.setEmailDomain(emailDomain);
        try {
            saveSettings();
        } catch (IOException e) {
            settings.setEmailDomain(previousDomain);
            throw e;
        }
    }

    /**
     * Returns {@code true} if the argument is a valid string to use as the email domain.
     * If this method returns {@code true}, using the same string when calling {@link Archive#setEmailDomain(String)}
     * will never throw an {@code IllegalArgumentException}.
     *
     * @param emailDomain the domain
     * @return {@code true} if the argument is a valid email domain
     * @pre {@code emailDomain != null}
     */
    public boolean isValidEmailDomain(String emailDomain) {
        if (emailDomain == null) {
            throw new IllegalArgumentException("emailDomain cannot be null");
        }
        return settings.isEmailDomainFormatValid(emailDomain);
    }


    /**
     * Saves bookings to disk via `BookingFileStorage`.
     * @throws IOException If writing fails.
     */
    public void saveBookings() throws IOException {
        bookingStorage.save();
    }

    /**
     * Loads bookings from disk via `BookingFileStorage`.
     * @throws IOException If the file cannot be read or is corrupted.
     */
    public void loadBookings() throws IOException {
        bookingStorage.load();
    }

    /**
     * Saves classrooms to disk via `ClassroomFileStorage`.
     * @throws IOException If writing fails.
     */
    public void saveClassrooms() throws IOException {
        classroomStorage.save();
    }

    /**
     * Loads classrooms from disk via `ClassroomFileStorage` (UC19).
     * @throws IOException If the file cannot be read or is corrupted.
     */
    public void loadClassrooms() throws IOException {
        classroomStorage.load();
    }

    /**
     * Saves professors to disk via `ProfessorFileStorage`.
     * @throws IOException If writing fails.
     */
    public void saveProfessors() throws IOException {
        professorStorage.save();
    }

    /**
     * Loads professors from disk via `ProfessorFileStorage`.
     * @throws IOException If the file cannot be read or is corrupted.
     */
    public void loadProfessors() throws IOException {
        professorStorage.load();
    }

    /**
     * Saves settings to disk via `SettingsFileStorage`.
     * @throws IOException If writing fails.
     */
    public void saveSettings() throws IOException {
        settingsStorage.save();
    }

    /**
     * Loads settings from disk via `SettingsFileStorage`.
     * @throws IOException If the file cannot be read or contains invalid data.
     */
    public void loadSettings() throws IOException {
        settingsStorage.load();
    }

    /**
     * Loads all archive and configuration files from disk and reports any failures (FI5.1, FI5.3, FI5.4, FI5.8, FI5.9, UC19).
     *
     * Missing files are ignored unless loaded bookings depend on missing classrooms or professors (FI5.4).
     *
     * @return Unmodifiable list of {@code FailedLoad} entries for storages that failed to load (empty if all succeeded).
     */
    public @NotNull List<FailedLoad> loadAll() {
        List<FailedLoad> failed = new ArrayList<>();
        boolean classroomsMissing = false;
        boolean professorsMissing = false;

        for (StorageType type : StorageType.values()) {
            try {
                loadStorage(type);
            } catch (FileNotFoundException e) {
                // Missing files are expected on first run (FI5.3), unless loaded bookings depend on them (FI5.4)
                if (type == StorageType.CLASSROOMS) {
                    classroomsMissing = true;
                } else if (type == StorageType.PROFESSORS) {
                    professorsMissing = true;
                }
            } catch (IOException e) {
                failed.add(new FailedLoad(type, e));
            }
        }

        if (classroomsMissing && hasBookingsWithMissingClassroom()) {
            failed.add(new FailedLoad(StorageType.CLASSROOMS, new FileNotFoundException(StorageType.CLASSROOMS.getFileName())));
        }

        if (professorsMissing && hasBookingsWithMissingProfessor()) {
            failed.add(new FailedLoad(StorageType.PROFESSORS, new FileNotFoundException(StorageType.PROFESSORS.getFileName())));
        }

        return Collections.unmodifiableList(failed);
    }

    private void loadStorage(StorageType type) throws IOException {
        switch (type) {
            case PROFESSORS:
                loadProfessors();
                break;
            case CLASSROOMS:
                loadClassrooms();
                break;
            case BOOKINGS:
                loadBookings();
                break;
            case SETTINGS:
                loadSettings();
                break;
        }
    }

    /**
     * Clears all classrooms, professors, and bookings in memory without modifying files on disk (FI5.4, FI5.10, UC19).
     *
     * @post Classroom registry, professor registry, and booking handler are empty in memory; files on disk are untouched.
     */
    public void clearArchive() {
        bookingHandler.clearBookings();
        classroomRegistry.clearClassrooms();
        professorRegistry.clearProfessors();
    }

    /**
     * Discards all bookings (including past bookings and recurring series occurrences) whose
     * referenced classroom or professor is absent from the loaded registries (FI5.6, UC19).
     *
     * Does not modify files on disk (FI5.10).
     *
     * @return Number of discarded bookings.
     * @post No booking referencing an unknown classroom or professor remains in memory.
     */
    public int discardOrphanedBookings() {
        return bookingHandler.discardBookingsIf(
                booking -> isClassroomMissing(booking) || isProfessorMissing(booking)
        );
    }

    /**
     * Checks whether at least one loaded booking references a classroom missing from the registry (FI5.4).
     *
     * @return {@code true} if at least one booking has no matching classroom (active or deleted).
     */
    public boolean hasBookingsWithMissingClassroom() {
        return hasBookingMatching(this::isClassroomMissing);
    }

    /**
     * Checks whether at least one loaded booking references a professor missing from the registry (FI5.4).
     *
     * @return {@code true} if at least one booking has no matching professor (active or deleted).
     */
    public boolean hasBookingsWithMissingProfessor() {
        return hasBookingMatching(this::isProfessorMissing);
    }

    private boolean hasBookingMatching(Predicate<Booking> predicate) {
        for (Booking booking : bookingHandler.getBookings()) {
            if (predicate.test(booking)) {
                return true;
            }
        }
        return false;
    }

    private boolean isClassroomMissing(Booking booking) {
        return classroomRegistry.getClassroom(booking.getClassroomId(), true) == null;
    }

    private boolean isProfessorMissing(Booking booking) {
        return professorRegistry.getProfessor(booking.getProfessorEmail(), true) == null;
    }

    /**
     * Executes a bulk save using {@code PersistentFileStorage.bulkSave(Collection)}.
     *
     * @param storages the storages to save
     */
    protected void bulkSave(@NotNull List<PersistentFileStorage> storages) throws IOException {
        PersistentFileStorage.bulkSave(storages);
    }


    private boolean isFuture(Booking booking, LocalDateTime now) {
        LocalDateTime bookingStart = LocalDateTime.of(
                booking.getDate(),
                LocalTime.of(booking.getStart().getHour().getHour(), booking.getStart().getHour().getMinute())
        );
        return bookingStart.isAfter(now);
    }

    private void validateEmail(String email) throws InvalidEmailFormatException {
        if (email == null || email.isEmpty() || email.matches(".*\\s.*")) {
            throw new InvalidEmailFormatException(email, InvalidEmailFormatException.Reason.INVALID_SYNTAX);
        }
        int atIndex = email.indexOf('@');
        if (atIndex <= 0 || atIndex != email.lastIndexOf('@') || atIndex == email.length() - 1) {
            throw new InvalidEmailFormatException(email, InvalidEmailFormatException.Reason.INVALID_SYNTAX);
        }
        String domain = email.substring(atIndex + 1);
        if (!settings.isEmailDomainFormatValid(domain)) {
            throw new InvalidEmailFormatException(email, InvalidEmailFormatException.Reason.INVALID_SYNTAX);
        }
        if (!domain.equalsIgnoreCase(settings.getEmailDomain())) {
            throw new InvalidEmailFormatException(email, InvalidEmailFormatException.Reason.INVALID_DOMAIN);
        }
    }

    private void restoreBooking(Booking booking) {
        try {
            if (booking instanceof GroupedBooking) {
                GroupedBooking grouped = (GroupedBooking) booking;
                BookingGroup group = grouped.getGroup();
                boolean groupWasRemoved = !bookingHandler.getBookingGroups().contains(group);
                BookingRequest addToGroup = group.add(
                        grouped.getClassroomId(),
                        grouped.getDate(),
                        grouped.getStart().getHour(),
                        grouped.getEnd().getHour()
                );
                if (addToGroup.success()) {
                    addToGroup.apply();
                    if (groupWasRemoved) {
                        GroupBookingRequest restoreGroup = bookingHandler.requestBooking(group);
                        if (restoreGroup.success()) {
                            restoreGroup.apply();
                        }
                    } else {
                        BookingRequest restoreOccurrence = bookingHandler.requestBooking(addToGroup.getAddedBooking());
                        if (restoreOccurrence.success()) {
                            restoreOccurrence.apply();
                        }
                    }
                }
            } else {
                BookingRequest restoreSingle = bookingHandler.requestBooking(booking);
                if (restoreSingle.success()) {
                    restoreSingle.apply();
                }
            }
        } catch (IOException ignored) {
            // In-memory operations only
        }
    }

}

package com.github.vpicariello.model.professor;

import java.util.Locale;

/**
 * @brief Represents a university professor (ED1.2).
 *
 * Identified by an immutable institutional email; supports logical deletion
 * (FI4.11) and ordering by surname and name (with email as tie-breaker, FI2.9).
 *
 * @par Invariant
 * `email`, `name`, and `surname` are non-null and non-blank;
 * `email` is immutable (FI2.6).
 *
 * @author Flavia
 *
 * @see ProfessorRegistry
 */
public class Professor implements Comparable<Professor> {

    /**
     * @brief Immutable institutional email uniquely identifying the professor.
     */
    private final String email;

    /**
     * @brief Professor's first name.
     */
    private String name;

    /**
     * @brief Professor's last name.
     */
    private String surname;

    /**
     * @brief Logical deletion flag.
     */
    private boolean deleted;

    /**
     * @brief Creates a new professor with the specified deletion state (used
     * when deserializing from file, FI4.11).
     * @param email Institutional email address.
     * @param name First name.
     * @param surname Last name.
     * @param deleted `true` if logically deleted, `false` if active.
     * @pre `email`, `name`, and `surname` are non-null and non-blank (FI2.1).
     * @post The professor is initialized with `isDeleted() == deleted`.
     * @throws IllegalArgumentException If `email`, `name`, or `surname` is
     * `null` or blank.
     */
    public Professor(String email, String name, String surname, boolean deleted) {
        this.email = requireNonBlank(email);
        this.name = requireNonBlank(name);
        this.surname = requireNonBlank(surname);
        this.deleted = deleted;
    }

    /**
     * @brief Creates a new active professor.
     * @param email Institutional email address.
     * @param name First name.
     * @param surname Last name.
     * @pre `email`, `name`, and `surname` are non-null and non-blank (FI2.1).
     * @post The professor is initialized as active (`isDeleted() == false`).
     * @throws IllegalArgumentException If `email`, `name`, or `surname` is
     * `null` or blank.
     */
    public Professor(String email, String name, String surname) {
        this(email, name, surname, false);
    }

    /**
     * @brief Returns the professor's email.
     * @return Institutional email address.
     */
    public String getEmail() {
        return email;
    }

    /**
     * @brief Returns the professor's first name.
     * @return First name.
     */
    public String getName() {
        return name;
    }

    /**
     * @brief Returns the professor's last name.
     * @return Last name.
     */
    public String getSurname() {
        return surname;
    }

    /**
     * @brief Returns whether the professor is logically deleted.
     * @return `true` if deleted, `false` if active.
     */
    public boolean isDeleted() {
        return deleted;
    }

    /**
     * @brief Updates the professor's first name (FI2.5).
     * @param name New first name.
     * @pre `name` is non-null and non-blank (UC7).
     * @post `getName()` reflects the updated first name.
     * @throws IllegalArgumentException If `name` is `null` or blank.
     * @warning Do not call directly on a professor stored in ProfessorRegistry;
     * use ProfessorRegistry.updateProfessor instead.
     */
    public void setName(String name) {
        this.name = requireNonBlank(name);
    }

    /**
     * @brief Updates the professor's last name (FI2.5).
     * @param surname New last name.
     * @pre `surname` is non-null and non-blank (UC7).
     * @post `getSurname()` reflects the updated last name.
     * @throws IllegalArgumentException If `surname` is `null` or blank.
     * @warning Do not call directly on a professor stored in ProfessorRegistry;
     * use ProfessorRegistry.updateProfessor instead.
     */
    public void setSurname(String surname) {
        this.surname = requireNonBlank(surname);
    }

    /**
     * @brief Marks the professor as logically deleted (FI4.11).
     * @note Package-private: for internal use by ProfessorRegistry.
     * @post `isDeleted() == true`.
     */
    void markDeleted() {
        this.deleted = true;
    }

    /**
     * @brief Restores a logically deleted professor.
     * @note Package-private: for internal use by ProfessorRegistry.
     * @post `isDeleted() == false`.
     */
    void unmarkDeleted() {
        this.deleted = false;
    }

    /**
     * @brief Compares this professor with another by surname and name, using
     * email as tie-breaker (FI2.9).
     * @param o Professor to compare with.
     * @return Negative, zero, or positive integer as this professor is less
     * than, equal to, or greater than `o`.
     * @throws NullPointerException If `o` is `null`.
     */
    @Override
    public int compareTo(Professor o) {
        if (o == null) {
            throw new NullPointerException();
        }
        int cmp = this.surname.compareToIgnoreCase(o.surname);
        if (cmp != 0) {
            return cmp;
        }
        cmp = this.name.compareToIgnoreCase(o.name);
        if (cmp != 0) {
            return cmp;
        }
        return this.email.compareToIgnoreCase(o.email);
    }

    /**
     * @brief Checks equality based on case-insensitive email (FI2.2).
     * @param o Object to compare with.
     * @return `true` if `o` is a `Professor` with the same email, `false`
     * otherwise.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null) {
            return false;
        }
        if (!(o instanceof Professor)) {
            return false;
        }
        Professor other = (Professor) o;
        return this.email.equalsIgnoreCase(other.email);
    }

    /**
     * @brief Returns a hash code derived from the case-insensitive email.
     * @return Hash code consistent with `equals(Object)`.
     */
    @Override
    public int hashCode() {
        return 31 * email.toLowerCase(Locale.ROOT).hashCode();
    }

    private static String requireNonBlank(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException();
        }
        return value.trim();
    }
}

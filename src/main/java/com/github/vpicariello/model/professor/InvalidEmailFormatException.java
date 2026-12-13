package com.github.vpicariello.model.professor;

/**
 * @brief Checked exception thrown when a professor's email is invalid (FI2.3,
 * FI2.4).
 *
 * Carries a typed `Reason` so controllers can build localized Italian error
 * messages without relying on exception text (IU3, NF1).
 *
 * @par Invariant
 * `reason != null`; both `email` and `reason` are immutable.
 * 
 * @author Flavia
 * @see Professor
 */
public class InvalidEmailFormatException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * @brief Reason why an email address was rejected.
     */
    public enum Reason {
        /**
         * @brief Email does not satisfy syntactic rules (FI2.3).
         */
        INVALID_SYNTAX,
        /**
         * @brief Email domain does not match the configured institutional
         * domain (FI2.4).
         */
        INVALID_DOMAIN
    }

    /**
     * @brief Rejected email string.
     */
    private final String email;

    /**
     * @brief Typed validation failure reason.
     */
    private final Reason reason;

    /**
     * @brief Creates a new exception for an invalid email address.
     * @param email Rejected email string (may be `null`).
     * @param reason Validation failure reason.
     * @pre `reason != null`.
     * @post `getEmail()` returns `email` and `getReason()` returns `reason`.
     */
    public InvalidEmailFormatException(String email, Reason reason) {
        super();
        this.email = email;
        this.reason = reason;
    }

    /**
     * @brief Returns the rejected email string.
     * @return Rejected email string (may be `null`).
     */
    public String getEmail() {
        return email;
    }

    /**
     * @brief Returns the reason why the email was rejected.
     * @return Validation failure reason (`INVALID_SYNTAX` or `INVALID_DOMAIN`).
     */
    public Reason getReason() {
        return reason;
    }
}

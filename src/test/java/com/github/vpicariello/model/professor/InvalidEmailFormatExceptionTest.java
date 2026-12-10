package com.github.vpicariello.model.professor;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * @brief Unit tests for `InvalidEmailFormatException`.
 * @author Flavia
 */
public class InvalidEmailFormatExceptionTest {

    @Test
    public void testInvalidSyntax() {
        InvalidEmailFormatException ex = new InvalidEmailFormatException("not-an-email", InvalidEmailFormatException.Reason.INVALID_SYNTAX);

        assertEquals("not-an-email", ex.getEmail());
        assertEquals(InvalidEmailFormatException.Reason.INVALID_SYNTAX, ex.getReason());
        // Model exceptions carry no UI text; localized messages are built by controllers (NF1).
        assertNull(ex.getMessage());
    }

    @Test
    public void testInvalidDomain() {
        InvalidEmailFormatException ex = new InvalidEmailFormatException("mario@gmail.com", InvalidEmailFormatException.Reason.INVALID_DOMAIN);

        assertEquals("mario@gmail.com", ex.getEmail());
        assertEquals(InvalidEmailFormatException.Reason.INVALID_DOMAIN, ex.getReason());
        assertNull(ex.getMessage());
    }

    @Test
    public void testNullEmail() {
        // Verifies the contract allowing a null rejected email without throwing NullPointerException.
        InvalidEmailFormatException ex = new InvalidEmailFormatException(null, InvalidEmailFormatException.Reason.INVALID_SYNTAX);

        assertNull(ex.getEmail());
        assertEquals(InvalidEmailFormatException.Reason.INVALID_SYNTAX, ex.getReason());
    }
}

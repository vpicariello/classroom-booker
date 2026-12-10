package com.github.vpicariello.model.professor;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * @brief Unit tests for `Professor`.
 * @author Flavia
 */
public class ProfessorTest {

    @Test
    public void constructorInitializesFieldsAndActiveState() {
        Professor p = new Professor("  m.rossi@unisa.it ", " Mario ", " Rossi ");

        assertEquals("m.rossi@unisa.it", p.getEmail());
        assertEquals("Mario", p.getName());
        assertEquals("Rossi", p.getSurname());
        assertFalse(p.isDeleted());
    }

    @Test
    public void constructorWithDeletedFlagSetsState() {
        Professor activeProf = new Professor("a.bianchi@unisa.it", "Anna", "Bianchi", false);
        Professor deletedProf = new Professor("m.rossi@unisa.it", "Mario", "Rossi", true);

        assertFalse(activeProf.isDeleted());
        assertTrue(deletedProf.isDeleted());
    }

    @Test
    public void constructorRejectsNullOrBlankEmail() {
        try {
            new Professor(null, "Mario", "Rossi");
            fail("Expected IllegalArgumentException for null email");
        } catch (IllegalArgumentException expected) {
        }

        try {
            new Professor("   ", "Mario", "Rossi");
            fail("Expected IllegalArgumentException for blank email");
        } catch (IllegalArgumentException expected) {
        }
    }

    @Test
    public void constructorRejectsNullOrBlankNameAndSurname() {
        try {
            new Professor("m.rossi@unisa.it", null, "Rossi");
            fail("Expected IllegalArgumentException for null name");
        } catch (IllegalArgumentException expected) {
        }

        try {
            new Professor("m.rossi@unisa.it", "", "Rossi");
            fail("Expected IllegalArgumentException for blank name");
        } catch (IllegalArgumentException expected) {
        }

        try {
            new Professor("m.rossi@unisa.it", "Mario", null);
            fail("Expected IllegalArgumentException for null surname");
        } catch (IllegalArgumentException expected) {
        }

        try {
            new Professor("m.rossi@unisa.it", "Mario", "  ");
            fail("Expected IllegalArgumentException for blank surname");
        } catch (IllegalArgumentException expected) {
        }
    }

    @Test
    public void settersUpdateNameAndSurname() {
        Professor p = new Professor("m.rossi@unisa.it", "Mario", "Rossi");

        p.setName(" Marco ");
        p.setSurname(" Bianchi ");

        assertEquals("Marco", p.getName());
        assertEquals("Bianchi", p.getSurname());
        assertEquals("m.rossi@unisa.it", p.getEmail());
    }

    @Test
    public void settersRejectNullOrBlankValues() {
        Professor p = new Professor("m.rossi@unisa.it", "Mario", "Rossi");

        try {
            p.setName(null);
            fail("Expected IllegalArgumentException for null name");
        } catch (IllegalArgumentException expected) {
        }

        try {
            p.setName("   ");
            fail("Expected IllegalArgumentException for blank name");
        } catch (IllegalArgumentException expected) {
        }

        try {
            p.setSurname(null);
            fail("Expected IllegalArgumentException for null surname");
        } catch (IllegalArgumentException expected) {
        }

        try {
            p.setSurname("");
            fail("Expected IllegalArgumentException for blank surname");
        } catch (IllegalArgumentException expected) {
        }
    }

    @Test
    public void markDeletedAndUnmarkDeletedToggleFlag() {
        Professor p = new Professor("m.rossi@unisa.it", "Mario", "Rossi");

        assertFalse(p.isDeleted());
        p.markDeleted();
        assertTrue(p.isDeleted());
        p.unmarkDeleted();
        assertFalse(p.isDeleted());
    }

    @Test
    public void equalsAndHashCodeAreCaseInsensitiveOnEmail() {
        Professor p1 = new Professor("M.Rossi@UNISA.it", "Mario", "Rossi");
        Professor p2 = new Professor("m.rossi@unisa.it", "Marco", "Bianchi");
        Professor p3 = new Professor("l.verdi@unisa.it", "Mario", "Rossi");

        assertEquals(p1, p1);
        assertEquals(p1, p2);
        assertEquals(p2, p1);
        assertEquals(p1.hashCode(), p2.hashCode());
        assertNotEquals(p1, p3);
        assertNotEquals(p1, null);
        assertNotEquals(p1, "m.rossi@unisa.it");
    }

    @Test
    public void compareToOrdersBySurnameThenNameThenEmail() {
        Professor bianchi = new Professor("z@unisa.it", "Zeno", "Bianchi");
        Professor rossiAnna = new Professor("a.rossi@unisa.it", "Anna", "rossi");
        Professor rossiMario1 = new Professor("m.rossi1@unisa.it", "Mario", "Rossi");
        Professor rossiMario2 = new Professor("m.rossi2@unisa.it", "Mario", "Rossi");
        Professor rossiMario1SameCaseDiff = new Professor("M.ROSSI1@UNISA.IT", "mario", "rossi");

        assertTrue(bianchi.compareTo(rossiAnna) < 0);
        assertTrue(rossiAnna.compareTo(rossiMario1) < 0);
        assertTrue(rossiMario1.compareTo(rossiMario2) < 0);
        assertTrue(rossiMario2.compareTo(rossiMario1) > 0);
        assertEquals(0, rossiMario1.compareTo(rossiMario1SameCaseDiff));
    }

    @Test
    public void compareToThrowsNullPointerExceptionOnNull() {
        Professor p = new Professor("m.rossi@unisa.it", "Mario", "Rossi");

        try {
            p.compareTo(null);
            fail("Expected NullPointerException");
        } catch (NullPointerException expected) {
        }
    }
}

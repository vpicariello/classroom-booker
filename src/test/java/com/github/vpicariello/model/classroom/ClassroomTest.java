package com.github.vpicariello.model.classroom;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClassroomTest {

    // Valid constructors and getters
    @Test
    void testValidConstructorsAndGetters() {
        Classroom c = new Classroom("F-01", "Aula Magna", Building.F, 0, 220);
        assertEquals("F-01", c.getId());
        assertEquals("Aula Magna", c.getName());
        assertEquals(Building.F, c.getBuilding());
        assertEquals(0, c.getFloor());
        assertEquals(220, c.getCapacity());
        assertFalse(c.isDeleted());

        // Constructor with deleted flag and negative floor
        Classroom deleted = new Classroom("A", "Seminterrato", Building.A, -1, 1, true);
        assertEquals(-1, deleted.getFloor());
        assertTrue(deleted.isDeleted());

        // Max allowed id length (20 chars)
        Classroom maxId = new Classroom("LAB-INF-012345678901", "Lab", Building.E, 2, 40);
        assertEquals("LAB-INF-012345678901", maxId.getId());
    }

    // Invalid classroom id format
    @Test
    void testInvalidIdValidation() {
        assertThrows(IllegalArgumentException.class, () -> new Classroom(null, "Aula", Building.A, 1, 30));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("", "Aula", Building.A, 1, 30));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("   ", "Aula", Building.A, 1, 30));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F 01", "Aula", Building.A, 1, 30));   // space
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F_01", "Aula", Building.A, 1, 30));   // underscore
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F.01", "Aula", Building.A, 1, 30));   // dot
        assertThrows(IllegalArgumentException.class, () -> new Classroom("123456789012345678901", "Aula", Building.A, 1, 30)); // 21 chars
    }

    // Invalid fields and setters
    @Test
    void testInvalidFieldsAndSetters() {
        // Invalid constructor arguments
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F-01", null, Building.F, 0, 50));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F-01", "   ", Building.F, 0, 50));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F-01", "Aula", null, 0, 50));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F-01", "Aula", Building.F, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F-01", "Aula", Building.F, 0, -10));

        // Valid and invalid setters
        Classroom c = new Classroom("F-01", "Aula 1", Building.F, 1, 50);

        c.setName("Aula 2");
        c.setBuilding(Building.C);
        c.setFloor(-2);
        c.setCapacity(100);

        assertEquals("Aula 2", c.getName());
        assertEquals(Building.C, c.getBuilding());
        assertEquals(-2, c.getFloor());
        assertEquals(100, c.getCapacity());

        assertThrows(IllegalArgumentException.class, () -> c.setName(null));
        assertThrows(IllegalArgumentException.class, () -> c.setName("  "));
        assertThrows(IllegalArgumentException.class, () -> c.setBuilding(null));
        assertThrows(IllegalArgumentException.class, () -> c.setCapacity(0));
        assertThrows(IllegalArgumentException.class, () -> c.setCapacity(-5));
    }

    // Logical deletion and restore
    @Test
    void testLogicalDeletion() {
        Classroom c = new Classroom("E-14", "Lab SW", Building.E, 1, 60);
        assertFalse(c.isDeleted());

        c.markDeleted();
        assertTrue(c.isDeleted());

        c.unmarkDeleted();
        assertFalse(c.isDeleted());
    }

    // Case-insensitive ordering and equality by id
    @Test
    void testCompareToEqualsHashCode() {
        Classroom a = new Classroom("a-01", "Aula A", Building.A, 0, 30);
        Classroom b = new Classroom("B-01", "Aula B", Building.B, 0, 40);
        Classroom fUpper = new Classroom("F-01", "Aula F1", Building.F, 0, 100);
        Classroom fLower = new Classroom("f-01", "Altro nome", Building.C, 2, 50);

        // Case-insensitive compareTo
        assertTrue(a.compareTo(b) < 0);
        assertTrue(b.compareTo(a) > 0);
        assertEquals(0, fUpper.compareTo(fLower));
        assertThrows(NullPointerException.class, () -> a.compareTo(null));

        // Case-insensitive equals and hashCode
        assertEquals(fUpper, fLower);
        assertEquals(fUpper.hashCode(), fLower.hashCode());
        assertNotEquals(a, b);
        assertFalse(a.equals(null));
        assertFalse(a.equals("a-01"));
    }
}
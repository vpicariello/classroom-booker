package com.github.vpicariello.model.classroom;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClassroomTest {

    // 1. Costruttori validi (5 e 6 parametri), lunghezze limite id (1 e 20) e piano negativo (FI1.5)
    @Test
    void testValidConstructorsAndGetters() {
        Classroom c = new Classroom("F-01", "Aula Magna", Building.F, 0, 220);
        assertEquals("F-01", c.getId());
        assertEquals("Aula Magna", c.getName());
        assertEquals(Building.F, c.getBuilding());
        assertEquals(0, c.getFloor());
        assertEquals(220, c.getCapacity());
        assertFalse(c.isDeleted());

        // Costruttore deserializzazione con deleted = true e piano negativo
        Classroom deleted = new Classroom("A", "Seminterrato", Building.A, -1, 1, true);
        assertEquals(-1, deleted.getFloor());
        assertTrue(deleted.isDeleted());

        // Codice esatto di 20 caratteri (estremo superiore FI1.3)
        Classroom maxId = new Classroom("LAB-INF-012345678901", "Lab", Building.E, 2, 40);
        assertEquals("LAB-INF-012345678901", maxId.getId());
    }

    // 2. Validazione formato codice aula (FI1.3)
    @Test
    void testInvalidIdValidation() {
        assertThrows(IllegalArgumentException.class, () -> new Classroom(null, "Aula", Building.A, 1, 30));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("", "Aula", Building.A, 1, 30));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("   ", "Aula", Building.A, 1, 30));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F 01", "Aula", Building.A, 1, 30));   // spazio
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F_01", "Aula", Building.A, 1, 30));   // underscore
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F.01", "Aula", Building.A, 1, 30));   // punto
        assertThrows(IllegalArgumentException.class, () -> new Classroom("123456789012345678901", "Aula", Building.A, 1, 30)); // 21 caratteri
    }

    // 3. Validazione nome, edificio, capienza (FI1.4) e setter (FI1.5)
    @Test
    void testInvalidFieldsAndSetters() {
        // Errori nel costruttore
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F-01", null, Building.F, 0, 50));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F-01", "   ", Building.F, 0, 50));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F-01", "Aula", null, 0, 50));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F-01", "Aula", Building.F, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("F-01", "Aula", Building.F, 0, -10));

        // Setter validi e invalidi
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

    // 4. Cancellazione logica e ripristino (FI4.11)
    @Test
    void testLogicalDeletion() {
        Classroom c = new Classroom("E-14", "Lab SW", Building.E, 1, 60);
        assertFalse(c.isDeleted());

        c.markDeleted();
        assertTrue(c.isDeleted());

        c.unmarkDeleted();
        assertFalse(c.isDeleted());
    }

    // 5. Ordinamento e uguaglianza case-insensitive su id (FI1.2, FI1.10)
    @Test
    void testCompareToEqualsHashCode() {
        Classroom a = new Classroom("a-01", "Aula A", Building.A, 0, 30);
        Classroom b = new Classroom("B-01", "Aula B", Building.B, 0, 40);
        Classroom fUpper = new Classroom("F-01", "Aula F1", Building.F, 0, 100);
        Classroom fLower = new Classroom("f-01", "Altro nome", Building.C, 2, 50);

        // compareTo case-insensitive
        assertTrue(a.compareTo(b) < 0);
        assertTrue(b.compareTo(a) > 0);
        assertEquals(0, fUpper.compareTo(fLower));
        assertThrows(NullPointerException.class, () -> a.compareTo(null));

        // equals e hashCode case-insensitive su id
        assertEquals(fUpper, fLower);
        assertEquals(fUpper.hashCode(), fLower.hashCode());
        assertNotEquals(a, b);
        assertFalse(a.equals(null));
        assertFalse(a.equals("a-01"));
    }
}
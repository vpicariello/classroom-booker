package com.github.vpicariello.model.classroom;

import com.github.vpicariello.model.filter.Filter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * @brief Unit tests for `ClassroomRegistry`.
 * @author Flavia
 */
public class ClassroomRegistryTest {

    //Collects all elements from an iterator into a list to simplify order and size assertions in tests.
    private static List<Classroom> toList(Iterator<Classroom> iterator) {
        List<Classroom> list = new ArrayList<>();
        while (iterator.hasNext()) {
            list.add(iterator.next());
        }
        return list;
    }

    @Test
    public void testEmptyRegistry() {
        ClassroomRegistry registry = new ClassroomRegistry();

        assertTrue(registry.getActiveClassrooms().isEmpty());
        assertTrue(registry.getAllClassrooms().isEmpty());
        //Looking up any code on an empty registry returns null.
        assertNull(registry.getClassroom("F1", true));
    }

    @Test
    public void testAddAndGetClassroomCaseInsensitive() {
        ClassroomRegistry registry = new ClassroomRegistry();
        Classroom c = new Classroom("F1", "Aula Magna", Building.F, 0, 150);

        registry.addClassroom(c);

        assertEquals(c, registry.getClassroom("f1", false));
        assertEquals(c, registry.getClassroom("  F1 ", true));
        assertEquals(1, registry.getActiveClassrooms().size());
        assertEquals(1, registry.getAllClassrooms().size());
    }

    @Test
    public void testAddDuplicateCodeThrowsIllegalStateException() {
        ClassroomRegistry registry = new ClassroomRegistry();
        registry.addClassroom(new Classroom("F1", "Aula Magna", Building.F, 0, 150));

        //Duplicate of an active classroom (case-insensitive, FI1.2).
        try {
            registry.addClassroom(new Classroom("f1", "Altra Aula", Building.A, 1, 50));
            fail("Expected IllegalStateException for duplicate active code");
        } catch (IllegalStateException expected) {
        }

        //Duplicate of a logically deleted classroom must also be rejected (FI1.2, FI4.11).
        assertTrue(registry.removeClassroom("F1", false));
        try {
            registry.addClassroom(new Classroom("F1", "Nuova Aula", Building.B, 2, 80));
            fail("Expected IllegalStateException for duplicate logically deleted code");
        } catch (IllegalStateException expected) {
        }
    }

    @Test
    public void testAddAlreadyDeletedClassroom() {
        ClassroomRegistry registry = new ClassroomRegistry();
        Classroom deleted = new Classroom("C1", "Aula Storica", Building.C, 1, 60, true);

        registry.addClassroom(deleted);

        assertTrue(registry.getActiveClassrooms().isEmpty());
        assertEquals(1, registry.getAllClassrooms().size());
        assertNull(registry.getClassroom("C1", false));
        assertEquals(deleted, registry.getClassroom("c1", true));
    }

    @Test
    public void testActiveClassroomsAreSortedAndViewsAreUnmodifiable() {
        ClassroomRegistry registry = new ClassroomRegistry();
        Classroom f2 = new Classroom("F2", "Aula F2", Building.F, 1, 80);
        Classroom a1 = new Classroom("A1", "Aula A1", Building.A, 0, 120);
        Classroom f1 = new Classroom("F1", "Aula F1", Building.F, 0, 150);
        Classroom b2 = new Classroom("B2", "Aula B2", Building.B, 2, 60);

        registry.addClassroom(f2);
        registry.addClassroom(a1);
        registry.addClassroom(f1);
        registry.addClassroom(b2);

        //Active classrooms must be ordered by code (FI1.10).
        List<Classroom> ordered = new ArrayList<>(registry.getActiveClassrooms());
        assertEquals(a1, ordered.get(0));
        assertEquals(b2, ordered.get(1));
        assertEquals(f1, ordered.get(2));
        assertEquals(f2, ordered.get(3));

        //Verify that both returned views are unmodifiable and reject external mutations.
        try {
            registry.getActiveClassrooms().clear();
            fail("Expected UnsupportedOperationException on getActiveClassrooms");
        } catch (UnsupportedOperationException expected) {
        }

        try {
            registry.getAllClassrooms().clear();
            fail("Expected UnsupportedOperationException on getAllClassrooms");
        } catch (UnsupportedOperationException expected) {
        }
    }

    @Test
    public void testRemoveClassroomLogically() {
        ClassroomRegistry registry = new ClassroomRegistry();
        Classroom c = new Classroom("F1", "Aula Magna", Building.F, 0, 150);
        registry.addClassroom(c);

        assertTrue(registry.removeClassroom("f1", false));
        assertTrue(c.isDeleted());
        assertTrue(registry.getActiveClassrooms().isEmpty());
        assertEquals(1, registry.getAllClassrooms().size());
        assertNull(registry.getClassroom("F1", false));
        assertEquals(c, registry.getClassroom("F1", true));

        //Second logical deletion on an already deleted classroom returns false.
        assertFalse(registry.removeClassroom("F1", false));
        //Logical deletion of a non-existent classroom returns false.
        assertFalse(registry.removeClassroom("Z9", false));
    }

    @Test
    public void testRemoveClassroomPermanently() {
        ClassroomRegistry registry = new ClassroomRegistry();
        Classroom active = new Classroom("A1", "Aula A1", Building.A, 0, 100);
        Classroom deleted = new Classroom("B2", "Aula B2", Building.B, 1, 60);
        registry.addClassroom(active);
        registry.addClassroom(deleted);
        registry.removeClassroom("B2", false);

        //Permanent removal works on both active and logically deleted classrooms.
        assertTrue(registry.removeClassroom("a1", true));
        assertTrue(registry.removeClassroom("B2", true));
        //Removing an already permanently deleted (non-existent) classroom returns false.
        assertFalse(registry.removeClassroom("A1", true));
        
        assertTrue(registry.getActiveClassrooms().isEmpty());
        assertTrue(registry.getAllClassrooms().isEmpty());

        //Code is freed after permanent removal, so re-adding "A1" succeeds without throwing.
        Classroom newRoom = new Classroom("A1", "Nuova Aula A1", Building.A, 1, 90);
        registry.addClassroom(newRoom);
        assertEquals(1, registry.getActiveClassrooms().size());
        assertEquals(1, registry.getAllClassrooms().size());
        assertEquals(newRoom, registry.getClassroom("A1", false));
    }

    @Test
    public void testRestoreClassroom() {
        ClassroomRegistry registry = new ClassroomRegistry();
        Classroom c = new Classroom("F1", "Aula Magna", Building.F, 0, 150);
        registry.addClassroom(c);

        //Already active returns false.
        assertFalse(registry.restoreClassroom("F1"));

        //Deleted classroom is restored into activeClassrooms.
        registry.removeClassroom("F1", false);
        assertTrue(registry.restoreClassroom("f1"));
        assertFalse(c.isDeleted());
        assertEquals(1, registry.getActiveClassrooms().size());
        assertEquals(c, registry.getClassroom("F1", false));

        //Unknown code throws IllegalArgumentException.
        try {
            registry.restoreClassroom("Z9");
            fail("Expected IllegalArgumentException for unknown code");
        } catch (IllegalArgumentException expected) {
        }
    }

    @Test
    public void testClearClassrooms() {
        ClassroomRegistry registry = new ClassroomRegistry();
        registry.addClassroom(new Classroom("A1", "Aula A1", Building.A, 0, 100));
        registry.addClassroom(new Classroom("B2", "Aula B2", Building.B, 1, 60, true));

        registry.clearClassrooms();

        assertTrue(registry.getActiveClassrooms().isEmpty());
        assertTrue(registry.getAllClassrooms().isEmpty());
    }

    @Test
    public void testAllMatchingByCodeAndNameSubstring() {
        ClassroomRegistry registry = new ClassroomRegistry();
        Classroom a1 = new Classroom("A1", "Aula Magna", Building.A, 0, 200);
        Classroom f2 = new Classroom("F2", "Laboratorio Informatica", Building.F, 1, 60);
        Classroom f3 = new Classroom("F3", "Aula Seminari", Building.F, 2, 40);
        Classroom deleted = new Classroom("F4", "Aula Magna Storica", Building.F, 0, 100, true);

        registry.addClassroom(a1);
        registry.addClassroom(f2);
        registry.addClassroom(f3);
        registry.addClassroom(deleted);

        //Code substring (case-insensitive, FI1.12); results sorted by code and deleted excluded.
        List<Classroom> fRooms = toList(registry.allMatching("f", null));
        assertEquals(2, fRooms.size());
        assertEquals(f2, fRooms.get(0));
        assertEquals(f3, fRooms.get(1));

        List<Classroom> onlyF3 = toList(registry.allMatching("F3", null));
        assertEquals(1, onlyF3.size());
        assertEquals(f3, onlyF3.get(0));

        //Name substring (case-insensitive, FI1.11); logically deleted classroom is excluded.
        List<Classroom> magna = toList(registry.allMatching("magna", null));
        assertEquals(1, magna.size());
        assertEquals(a1, magna.get(0));

        //Mid-word substring verifies contains-matching (not startsWith, FI1.11).
        List<Classroom> midWord = toList(registry.allMatching("format", null));
        assertEquals(1, midWord.size());
        assertEquals(f2, midWord.get(0));

        //Non-matching query returns empty result.
        assertTrue(toList(registry.allMatching("chimica", null)).isEmpty());
    }

    @Test
    public void testAllMatchingNullOrBlankInputAndFilters() {
        ClassroomRegistry registry = new ClassroomRegistry();
        Classroom a1 = new Classroom("A1", "Aula Magna", Building.A, 0, 200);
        Classroom f2 = new Classroom("F2", "Laboratorio Informatica", Building.F, 1, 60);
        Classroom f3 = new Classroom("F3", "Aula Seminari", Building.F, 2, 120);
        //Insert out of order to verify that allMatching returns results sorted by code (FI1.10).
        registry.addClassroom(f3);
        registry.addClassroom(a1);
        registry.addClassroom(f2);

        //Null or blank input with no filter returns all active classrooms sorted by code (UC5).
        List<Classroom> allFromNull = toList(registry.allMatching(null, null));
        assertEquals(3, allFromNull.size());
        assertEquals(a1, allFromNull.get(0));
        assertEquals(f2, allFromNull.get(1));
        assertEquals(f3, allFromNull.get(2));
   
        //Blank input produces the same sorted list of active classrooms as null input.
        assertEquals(allFromNull, toList(registry.allMatching("   ", null)));

        //Filter only by building with null text input (UC5 1a, FI1.14).
        Filter<Classroom> buildingF = new Filter<Classroom>() {
            @Override
            public boolean matches(Classroom value) {
                return value.getBuilding() == Building.F;
            }
        };
        List<Classroom> onlyBuildingF = toList(registry.allMatching(null, buildingF));
        assertEquals(2, onlyBuildingF.size());
        assertEquals(f2, onlyBuildingF.get(0));
        assertEquals(f3, onlyBuildingF.get(1));

        //Combine text search and minimum capacity filter (FI1.11, FI1.13, FI1.15-FI1.17).
        Filter<Classroom> minCapacity100 = new Filter<Classroom>() {
            @Override
            public boolean matches(Classroom value) {
                return value.getCapacity() >= 100;
            }
        };
        List<Classroom> largeAule = toList(registry.allMatching("aula", minCapacity100));
        assertEquals(2, largeAule.size());
        assertEquals(a1, largeAule.get(0));
        assertEquals(f3, largeAule.get(1));

        //Returned iterator is read-only.
        Iterator<Classroom> it = registry.allMatching(null, null);
        it.next();
        try {
            it.remove();
            fail("Expected UnsupportedOperationException on iterator.remove()");
        } catch (UnsupportedOperationException expected) {
        }
    }

    @Test
    public void testNullArgumentsThrowIllegalArgumentException() {
        ClassroomRegistry registry = new ClassroomRegistry();

        try {
            registry.addClassroom(null);
            fail("Expected IllegalArgumentException for null classroom");
        } catch (IllegalArgumentException expected) {
        }

        //Black-box check: null id must be rejected for both flag values (false and true).
        try {
            registry.getClassroom(null, false);
            fail("Expected IllegalArgumentException for null id");
        } catch (IllegalArgumentException expected) {
        }
        
        try {
            registry.getClassroom(null, true);
            fail("Expected IllegalArgumentException for null id (allowDeleted=true)");
        } catch (IllegalArgumentException expected) {
        }

        try {
            registry.removeClassroom(null, false);
            fail("Expected IllegalArgumentException for null id");
        } catch (IllegalArgumentException expected) {
        }
         
        try {
            registry.removeClassroom(null, true);
            fail("Expected IllegalArgumentException for null id (permanent=true)");
        } catch (IllegalArgumentException expected) {
        }

        try {
            registry.restoreClassroom(null);
            fail("Expected IllegalArgumentException for null id");
        } catch (IllegalArgumentException expected) {
        }
    }
}
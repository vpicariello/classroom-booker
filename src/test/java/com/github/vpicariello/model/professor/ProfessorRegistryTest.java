package com.github.vpicariello.model.professor;

import com.github.vpicariello.model.filter.Filter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * @brief Unit tests for `ProfessorRegistry`.
 * @author Flavia
 */
public class ProfessorRegistryTest {

    //Collects all elements from an iterator into a list to simplify order and size assertions in tests.
    private static List<Professor> toList(Iterator<Professor> iterator) {
        List<Professor> list = new ArrayList<>();
        while (iterator.hasNext()) {
            list.add(iterator.next());
        }
        return list;
    }

    @Test
    public void testEmptyRegistry() {
        ProfessorRegistry registry = new ProfessorRegistry();

        assertTrue(registry.getActiveProfessors().isEmpty());
        assertTrue(registry.getAllProfessors().isEmpty());
        assertNull(registry.getProfessor("m.rossi@unisa.it", true));
    }

    @Test
    public void testAddAndGetProfessorCaseInsensitive() {
        ProfessorRegistry registry = new ProfessorRegistry();
        Professor p = new Professor("M.Rossi@UNISA.it", "Mario", "Rossi");

        registry.addProfessor(p);

        assertEquals(p, registry.getProfessor("m.rossi@unisa.it", false));
        assertEquals(p, registry.getProfessor("  M.ROSSI@unisa.it ", true));
        assertEquals(1, registry.getActiveProfessors().size());
        assertEquals(1, registry.getAllProfessors().size());
    }

    @Test
    public void testAddDuplicateEmailThrowsIllegalStateException() {
        ProfessorRegistry registry = new ProfessorRegistry();
        registry.addProfessor(new Professor("m.rossi@unisa.it", "Mario", "Rossi"));

        //Duplicate of an active professor (case-insensitive, FI2.2).
        try {
            registry.addProfessor(new Professor("M.ROSSI@UNISA.IT", "Marco", "Bianchi"));
            fail("Expected IllegalStateException for duplicate active email");
        } catch (IllegalStateException expected) {
        }

        //Duplicate of a logically deleted professor must also be rejected (FI2.2, FI4.11).
        assertTrue(registry.removeProfessor("m.rossi@unisa.it", false));
        try {
            registry.addProfessor(new Professor("m.rossi@unisa.it", "Luca", "Verdi"));
            fail("Expected IllegalStateException for duplicate logically deleted email");
        } catch (IllegalStateException expected) {
        }
    }

    @Test
    public void testAddAlreadyDeletedProfessor() {
        ProfessorRegistry registry = new ProfessorRegistry();
        Professor deleted = new Professor("old@unisa.it", "Paolo", "Neri", true);

        registry.addProfessor(deleted);

        assertTrue(registry.getActiveProfessors().isEmpty());
        assertEquals(1, registry.getAllProfessors().size());
        assertNull(registry.getProfessor("old@unisa.it", false));
        assertEquals(deleted, registry.getProfessor("old@unisa.it", true));
    }

    @Test
    public void testActiveProfessorsAreSortedAndViewsAreUnmodifiable() {
        ProfessorRegistry registry = new ProfessorRegistry();
        Professor rossiMario2 = new Professor("m.rossi2@unisa.it", "Mario", "Rossi");
        Professor rossiMario1 = new Professor("m.rossi1@unisa.it", "Mario", "Rossi");
        Professor rossiAnna = new Professor("a.rossi@unisa.it", "Anna", "Rossi");
        Professor bianchi = new Professor("l.bianchi@unisa.it", "Luca", "Bianchi");

        registry.addProfessor(rossiMario2);
        registry.addProfessor(rossiAnna);
        registry.addProfessor(bianchi);
        registry.addProfessor(rossiMario1);

        List<Professor> ordered = new ArrayList<>(registry.getActiveProfessors());
        assertEquals(bianchi, ordered.get(0));
        assertEquals(rossiAnna, ordered.get(1));
        assertEquals(rossiMario1, ordered.get(2));
        assertEquals(rossiMario2, ordered.get(3));

        //Verify that both returned views are unmodifiable and reject external mutations.
        try {
            registry.getActiveProfessors().clear();
            fail("Expected UnsupportedOperationException on getActiveProfessors");
        } catch (UnsupportedOperationException expected) {
        }

        try {
            registry.getAllProfessors().clear();
            fail("Expected UnsupportedOperationException on getAllProfessors");
        } catch (UnsupportedOperationException expected) {
        }
    }

    @Test
    public void testUpdateProfessorReordersActiveSet() {
        ProfessorRegistry registry = new ProfessorRegistry();
        Professor p1 = new Professor("p1@unisa.it", "Mario", "Zeta");
        Professor p2 = new Professor("p2@unisa.it", "Luca", "Bianchi");

        registry.addProfessor(p1);
        registry.addProfessor(p2);

        //Changing surname from Zeta to Alessi must move p1 before Bianchi (FI2.5, FI2.9).
        registry.updateProfessor("P1@UNISA.IT", "Marco", "Alessi");

        assertEquals("Marco", p1.getName());
        assertEquals("Alessi", p1.getSurname());
        List<Professor> ordered = new ArrayList<>(registry.getActiveProfessors());
        assertEquals(p1, ordered.get(0));
        assertEquals(p2, ordered.get(1));
    }

    @Test
    public void testUpdateMissingOrDeletedOrInvalidThrowsException() {
        ProfessorRegistry registry = new ProfessorRegistry();
        registry.addProfessor(new Professor("m.rossi@unisa.it", "Mario", "Rossi"));
        registry.removeProfessor("m.rossi@unisa.it", false);

        //Updating a non-existent professor must fail (FI2.5).
        try {
            registry.updateProfessor("missing@unisa.it", "Anna", "Verdi");
            fail("Expected IllegalArgumentException for missing professor");
        } catch (IllegalArgumentException expected) {
        }

        //Updating a logically deleted professor must fail: only active professors can be modified (FI2.5, FI4.11).
        try {
            registry.updateProfessor("m.rossi@unisa.it", "Anna", "Verdi");
            fail("Expected IllegalArgumentException for logically deleted professor");
        } catch (IllegalArgumentException expected) {
        }

        //After restoring the professor, blank name values must still be rejected (UC7).
        registry.restoreProfessor("m.rossi@unisa.it");
        try {
            registry.updateProfessor("m.rossi@unisa.it", "   ", "Rossi");
            fail("Expected IllegalArgumentException for blank name");
        } catch (IllegalArgumentException expected) {
        }
    }

    @Test
    public void testRemoveProfessorLogically() {
        ProfessorRegistry registry = new ProfessorRegistry();
        Professor p = new Professor("m.rossi@unisa.it", "Mario", "Rossi");
        registry.addProfessor(p);

        assertTrue(registry.removeProfessor("M.ROSSI@unisa.it", false));
        assertTrue(p.isDeleted());
        assertTrue(registry.getActiveProfessors().isEmpty());
        assertEquals(1, registry.getAllProfessors().size());
        assertNull(registry.getProfessor("m.rossi@unisa.it", false));
        assertEquals(p, registry.getProfessor("m.rossi@unisa.it", true));

        //Second logical deletion on already deleted professor returns false.
        assertFalse(registry.removeProfessor("m.rossi@unisa.it", false));
        //Logical deletion of a non-existent professor returns false.
        assertFalse(registry.removeProfessor("missing@unisa.it", false));
    }

    @Test
    public void testRemoveProfessorPermanently() {
        ProfessorRegistry registry = new ProfessorRegistry();
        Professor active = new Professor("a@unisa.it", "Anna", "Bianchi");
        Professor deleted = new Professor("b@unisa.it", "Bruno", "Neri");
        registry.addProfessor(active);
        registry.addProfessor(deleted);
        registry.removeProfessor("b@unisa.it", false);

        //Permanent removal works on both active and logically deleted professors.
        assertTrue(registry.removeProfessor("a@unisa.it", true));
        assertTrue(registry.removeProfessor("b@unisa.it", true));
        assertFalse(registry.removeProfessor("a@unisa.it", true));
        assertTrue(registry.getActiveProfessors().isEmpty());
        assertTrue(registry.getAllProfessors().isEmpty());

        //Email is freed after permanent removal.
        Professor newProf = new Professor("a@unisa.it", "Alberto", "Verdi");
        registry.addProfessor(newProf);
        assertEquals(1, registry.getActiveProfessors().size());
        assertEquals(1, registry.getAllProfessors().size());
        assertEquals(newProf, registry.getProfessor("a@unisa.it", false));
    }

    @Test
    public void testRestoreProfessor() {
        ProfessorRegistry registry = new ProfessorRegistry();
        Professor p = new Professor("m.rossi@unisa.it", "Mario", "Rossi");
        registry.addProfessor(p);

        //Already active returns false.
        assertFalse(registry.restoreProfessor("m.rossi@unisa.it"));

        //Deleted professor is restored into activeProfessors.
        registry.removeProfessor("m.rossi@unisa.it", false);
        assertTrue(registry.restoreProfessor("M.ROSSI@unisa.it"));
        assertFalse(p.isDeleted());
        assertEquals(1, registry.getActiveProfessors().size());
        assertEquals(p, registry.getProfessor("m.rossi@unisa.it", false));

        //Unknown email throws IllegalArgumentException.
        try {
            registry.restoreProfessor("unknown@unisa.it");
            fail("Expected IllegalArgumentException for unknown email");
        } catch (IllegalArgumentException expected) {
        }
    }

    @Test
    public void testClearProfessors() {
        ProfessorRegistry registry = new ProfessorRegistry();
        registry.addProfessor(new Professor("a@unisa.it", "Anna", "Bianchi"));
        registry.addProfessor(new Professor("b@unisa.it", "Bruno", "Neri", true));

        registry.clearProfessors();

        assertTrue(registry.getActiveProfessors().isEmpty());
        assertTrue(registry.getAllProfessors().isEmpty());
    }

    @Test
    public void testAllMatchingByNameAndSurnamePrefixes() {
        ProfessorRegistry registry = new ProfessorRegistry();
        Professor mario = new Professor("m.rossi@unisa.it", "Mario", "Rossi");
        Professor roberto = new Professor("r.rossi@unisa.it", "Roberto", "Rossi");
        Professor anna = new Professor("a.deluca@unisa.it", "Anna Chiara", "De Luca");
        Professor deleted = new Professor("del@unisa.it", "Mario", "Rossi", true);

        registry.addProfessor(mario);
        registry.addProfessor(roberto);
        registry.addProfessor(anna);
        registry.addProfessor(deleted);

        //SRS FI2.10 examples: any order, prefixes, case-insensitive; logically deleted homonym is excluded.
        assertEquals(1, toList(registry.allMatching("Rossi Mario", null)).size());
        assertEquals(mario, toList(registry.allMatching("Mario Ro", null)).get(0));
        assertEquals(mario, toList(registry.allMatching("Ma R", null)).get(0));

        //Compound name/surname and backtracking case ("r rob" on Roberto Rossi).
        assertEquals(anna, toList(registry.allMatching("De Luca An", null)).get(0));
        assertEquals(roberto, toList(registry.allMatching("r rob", null)).get(0));

        //Same word cannot be matched twice ("Ros Ros" must not match Rossi).
        assertTrue(toList(registry.allMatching("Ros Ros", null)).isEmpty());

        //Non-prefix substring not present in email must not match.
        assertTrue(toList(registry.allMatching("ario", null)).isEmpty());
    }

    @Test
    public void testAllMatchingByEmailSubstring() {
        ProfessorRegistry registry = new ProfessorRegistry();
        Professor p1 = new Professor("m.rossi@unisa.it", "Mario", "Rossi");
        Professor p2 = new Professor("l.bianchi@unisa.it", "Luca", "Bianchi");
        registry.addProfessor(p1);
        registry.addProfessor(p2);

        //FI2.11: case-insensitive substring of email; results sorted by surname/name.
        List<Professor> allUnisa = toList(registry.allMatching("UNISA", null));
        assertEquals(2, allUnisa.size());
        assertEquals(p2, allUnisa.get(0));
        assertEquals(p1, allUnisa.get(1));

        List<Professor> onlyRossi = toList(registry.allMatching("ossi@", null));
        assertEquals(1, onlyRossi.size());
        assertEquals(p1, onlyRossi.get(0));
    }

    @Test
    public void testAllMatchingEmptyQueryAndOptionalFilter() {
        ProfessorRegistry registry = new ProfessorRegistry();
        Professor p1 = new Professor("m.rossi@unisa.it", "Mario", "Rossi");
        Professor p2 = new Professor("l.bianchi@unisa.it", "Luca", "Bianchi");
        registry.addProfessor(p1);
        registry.addProfessor(p2);

        //Blank query returns all active professors in sorted order.
        List<Professor> all = toList(registry.allMatching("   ", null));
        assertEquals(2, all.size());
        assertEquals(p2, all.get(0));
        assertEquals(p1, all.get(1));

        //Optional Filter restricts results (OCP, FI2.12).
        Filter<Professor> onlyRossiSurname = new Filter<Professor>() {
            @Override
            public boolean matches(Professor value) {
                return value.getSurname().equalsIgnoreCase("Rossi");
            }
        };
        List<Professor> filtered = toList(registry.allMatching("", onlyRossiSurname));
        assertEquals(1, filtered.size());
        assertEquals(p1, filtered.get(0));

        //Returned iterator is read-only.
        Iterator<Professor> it = registry.allMatching("", null);
        it.next();
        try {
            it.remove();
            fail("Expected UnsupportedOperationException on iterator.remove()");
        } catch (UnsupportedOperationException expected) {
        }
    }

    @Test
    public void testNullArgumentsThrowIllegalArgumentException() {
        ProfessorRegistry registry = new ProfessorRegistry();

        try {
            registry.addProfessor(null);
            fail("Expected IllegalArgumentException for null professor");
        } catch (IllegalArgumentException expected) {
        }

        try {
            registry.getProfessor(null, false);
            fail("Expected IllegalArgumentException for null email");
        } catch (IllegalArgumentException expected) {
        }

        try {
            registry.removeProfessor(null, false);
            fail("Expected IllegalArgumentException for null email");
        } catch (IllegalArgumentException expected) {
        }

        try {
            registry.restoreProfessor(null);
            fail("Expected IllegalArgumentException for null email");
        } catch (IllegalArgumentException expected) {
        }

        try {
            registry.allMatching(null, null);
            fail("Expected IllegalArgumentException for null input");
        } catch (IllegalArgumentException expected) {
        }

        try {
            registry.updateProfessor(null, "Mario", "Rossi");
            fail("Expected IllegalArgumentException for null email");
        } catch (IllegalArgumentException expected) {
        }
    }
}

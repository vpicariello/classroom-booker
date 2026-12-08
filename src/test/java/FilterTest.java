import com.github.vpicariello.model.filter.Filter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class FilterTest {

    @Test
    void testAnd() {
        Filter<Integer> greaterZero = i -> i > 0;
        Filter<Integer> lessTen = i -> i < 10;
        Filter<Integer> threeOrTwenty = i -> i == 3 || i == 20;

        Filter<Integer> betweenZeroTen = Filter.and(greaterZero, lessTen);
        assertFalse(betweenZeroTen.matches(0));
        assertFalse(betweenZeroTen.matches(10));
        assertFalse(betweenZeroTen.matches(14));
        assertFalse(betweenZeroTen.matches(-3));
        assertTrue(betweenZeroTen.matches(4));
        assertTrue(betweenZeroTen.matches(1));
        assertTrue(betweenZeroTen.matches(9));

        Filter<Integer> filterAll = Filter.and(greaterZero, lessTen, threeOrTwenty);
        assertFalse(filterAll.matches(0));
        assertFalse(filterAll.matches(10));
        assertFalse(filterAll.matches(14));
        assertFalse(filterAll.matches(-3));
        assertFalse(filterAll.matches(4));
        assertFalse(filterAll.matches(1));
        assertFalse(filterAll.matches(9));
        assertFalse(filterAll.matches(20));
        assertTrue(filterAll.matches(3));
    }

    @Test
    void testOr() {
        Filter<Integer> eqZero = i -> i == 0;
        Filter<Integer> eqOne = i -> i == 1;
        Filter<Integer> eq2 = i -> i == 2;

        Filter<Integer> zeroOrOne = Filter.or(eqZero, eqOne);
        assertFalse(zeroOrOne.matches(-13));
        assertFalse(zeroOrOne.matches(5));
        assertFalse(zeroOrOne.matches(-1));
        assertFalse(zeroOrOne.matches(2));
        assertTrue(zeroOrOne.matches(0));
        assertTrue(zeroOrOne.matches(1));


        Filter<Integer> zeroOrOneOrTwo = Filter.or(eqZero, eqOne, eq2);
        assertFalse(zeroOrOneOrTwo.matches(-13));
        assertFalse(zeroOrOneOrTwo.matches(5));
        assertFalse(zeroOrOneOrTwo.matches(-1));
        assertFalse(zeroOrOneOrTwo.matches(3));
        assertTrue(zeroOrOneOrTwo.matches(0));
        assertTrue(zeroOrOneOrTwo.matches(1));
        assertTrue(zeroOrOneOrTwo.matches(2));
    }

    @Test
    void testNot() {
        Filter<Integer> greaterZero = i -> i > 0;
        Filter<Integer> lessEqZero = Filter.not(greaterZero);

        assertFalse(lessEqZero.matches(4));
        assertFalse(lessEqZero.matches(1));
        assertTrue(greaterZero.matches(0));
        assertTrue(greaterZero.matches(-3));
    }
}

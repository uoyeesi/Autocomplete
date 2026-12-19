package io.github.uoyeesi.autocomplete;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class HeaviestInRangeTest {

    private static Term[] terms(long... weights) {
        Term[] terms = new Term[weights.length];
        for (int i = 0; i < weights.length; i++) {
            terms[i] = new Term("t" + i, weights[i]);
        }
        return terms;
    }

    @Test
    void it_finds_the_heaviest_in_a_stretch() {
        HeaviestInRange tree = new HeaviestInRange(terms(4, 9, 2, 7, 7, 1));

        assertEquals(1, tree.heaviest(0, 5));
        assertEquals(3, tree.heaviest(2, 5), "between equal weights the earlier wins");
        assertEquals(4, tree.heaviest(4, 5));
        assertEquals(2, tree.heaviest(2, 2));
    }

    @Test
    void it_agrees_with_looking_at_every_term_on_every_stretch() {
        SplittableRandom random = new SplittableRandom(8);
        for (int round = 0; round < 300; round++) {
            int n = 1 + random.nextInt(40);
            long[] weights = new long[n];
            for (int i = 0; i < n; i++) {
                weights[i] = random.nextInt(4);     // few values, so many ties
            }
            HeaviestInRange tree = new HeaviestInRange(terms(weights));
            for (int lo = 0; lo < n; lo++) {
                int expected = lo;
                for (int hi = lo; hi < n; hi++) {
                    if (weights[hi] > weights[expected]) {
                        expected = hi;
                    }
                    assertEquals(expected, tree.heaviest(lo, hi), "n=" + n + " from " + lo + " to " + hi);
                }
            }
        }
    }

    @Test
    void a_stretch_outside_the_list_is_refused() {
        HeaviestInRange tree = new HeaviestInRange(terms(1, 2, 3));

        assertThrows(IllegalArgumentException.class, () -> tree.heaviest(-1, 1));
        assertThrows(IllegalArgumentException.class, () -> tree.heaviest(1, 3));
        assertThrows(IllegalArgumentException.class, () -> tree.heaviest(2, 1));
    }
}

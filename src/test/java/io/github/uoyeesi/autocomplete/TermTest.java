package io.github.uoyeesi.autocomplete;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class TermTest {

    @Test
    void a_term_is_matched_by_its_text_in_lower_case() {
        Term term = new Term("New York", 20_201_249);

        assertEquals("New York", term.text());
        assertEquals("new york", term.key());
        assertEquals(20_201_249, term.weight());
        assertEquals("New York (20201249)", term.toString());
    }

    @Test
    void a_term_needs_text_and_a_weight_of_zero_or_more() {
        assertThrows(IllegalArgumentException.class, () -> new Term(null, 1));
        assertThrows(IllegalArgumentException.class, () -> new Term("", 1));
        assertThrows(IllegalArgumentException.class, () -> new Term("   ", 1));
        assertThrows(IllegalArgumentException.class, () -> new Term("Ohio", -1));
        assertEquals(0, new Term("Ohio", 0).weight());
    }

    @Test
    void terms_are_equal_when_their_text_and_weight_are() {
        assertEquals(new Term("Ohio", 5), new Term("Ohio", 5));
        assertEquals(new Term("Ohio", 5).hashCode(), new Term("Ohio", 5).hashCode());
        assertNotEquals(new Term("Ohio", 5), new Term("ohio", 5));
        assertNotEquals(new Term("Ohio", 5), new Term("Ohio", 6));
    }

    @Test
    void alphabetical_order_ignores_capitals() {
        List<Term> terms = new ArrayList<>(List.of(new Term("banana", 1), new Term("Apple", 1), new Term("apricot", 1), new Term("Banana", 2)));

        terms.sort(Term.ALPHABETICAL);

        assertEquals(List.of("Apple", "apricot", "Banana", "banana"), terms.stream().map(Term::text).toList());
    }

    @Test
    void heaviest_first_breaks_ties_alphabetically() {
        List<Term> terms = new ArrayList<>(List.of(new Term("b", 5), new Term("c", 9), new Term("a", 5)));

        terms.sort(Term.HEAVIEST_FIRST);

        assertEquals(List.of("c", "a", "b"), terms.stream().map(Term::text).toList());
    }

    @Test
    void comparing_by_prefix_looks_only_at_the_first_letters() {
        Term newYork = new Term("New York", 1);
        Term newJersey = new Term("new jersey", 1);
        Term ne = new Term("Ne", 1);

        assertEquals(0, Term.byPrefix(4).compare(newYork, newJersey), "both start \"new \"");
        assertTrue(Term.byPrefix(5).compare(newJersey, newYork) < 0, "\"new j\" comes before \"new y\"");
        assertTrue(Term.byPrefix(3).compare(ne, newYork) < 0, "a term shorter than the prefix comes first");
        assertEquals(0, Term.byPrefix(0).compare(ne, newYork), "an empty prefix matches everything");
        assertThrows(IllegalArgumentException.class, () -> Term.byPrefix(-1));
    }

    @Test
    void comparing_by_prefix_agrees_with_comparing_the_cut_off_texts() {
        SplittableRandom random = new SplittableRandom(3);
        String letters = "abAB ";
        for (int round = 0; round < 20_000; round++) {
            String x = word(random, letters);
            String y = word(random, letters);
            int length = random.nextInt(6);
            int expected = Integer.signum(cut(Term.toKey(x), length).compareTo(cut(Term.toKey(y), length)));
            assertEquals(expected, Integer.signum(Term.comparePrefixes(Term.toKey(x), Term.toKey(y), length)), x + " / " + y + " / " + length);
        }
    }

    @Test
    void the_prefix_order_never_contradicts_alphabetical_order() {
        // If it did, the terms sharing a prefix would not all sit together in the sorted list.
        SplittableRandom random = new SplittableRandom(4);
        for (int round = 0; round < 20_000; round++) {
            Term a = new Term("x" + word(random, "abcAB"), 1);
            Term b = new Term("x" + word(random, "abcAB"), 1);
            int length = random.nextInt(7);
            if (Term.ALPHABETICAL.compare(a, b) < 0) {
                assertTrue(Term.byPrefix(length).compare(a, b) <= 0, a + " / " + b + " / " + length);
            }
        }
    }

    private static String word(SplittableRandom random, String letters) {
        StringBuilder word = new StringBuilder();
        for (int i = random.nextInt(6); i > 0; i--) {
            word.append(letters.charAt(random.nextInt(letters.length())));
        }
        return word.toString();
    }

    private static String cut(String text, int length) {
        return text.substring(0, Math.min(length, text.length()));
    }
}

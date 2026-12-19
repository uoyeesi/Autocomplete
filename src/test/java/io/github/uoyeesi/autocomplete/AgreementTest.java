package io.github.uoyeesi.autocomplete;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

/**
 * The version that checks every term is simple enough to trust by reading it.
 * The binary searches are where mistakes hide: the ends of the list, runs of
 * equal terms, prefixes longer than the terms. So both answer the same random
 * prefixes over the same random terms, and must agree every time.
 */
class AgreementTest {

    @Test
    void both_versions_agree_on_thousands_of_prefixes() {
        // A short alphabet, with capitals and spaces, gives many shared prefixes and repeated words.
        List<Term> terms = Terms.random(20_000, 6, "abcAB ");
        SortedAutocomplete fast = new SortedAutocomplete(terms);
        ScanningAutocomplete plain = new ScanningAutocomplete(terms);
        SplittableRandom random = new SplittableRandom(7);
        String letters = "abcdABD ";

        for (int round = 0; round < 3_000; round++) {
            StringBuilder prefix = new StringBuilder();
            for (int i = random.nextInt(7); i > 0; i--) {
                prefix.append(letters.charAt(random.nextInt(letters.length())));
            }
            String p = prefix.toString();
            assertEquals(plain.count(p), fast.count(p), "count for \"" + p + "\"");
            for (int k : new int[] { 0, 1, 5, 50 }) {
                assertEquals(plain.top(p, k), fast.top(p, k), "top " + k + " for \"" + p + "\"");
            }
        }
    }

    @Test
    void both_versions_agree_when_many_terms_weigh_the_same() {
        // With only three different weights, the order among equals decides most of each answer.
        List<Term> terms = Terms.random(5_000, 10, "abAB").stream()
            .map(term -> new Term(term.text(), term.weight() % 3))
            .toList();
        SortedAutocomplete fast = new SortedAutocomplete(terms);
        ScanningAutocomplete plain = new ScanningAutocomplete(terms);
        for (String p : new String[] { "", "a", "A", "b", "ab", "BA", "aab", "bbb", "abab" }) {
            for (int k : new int[] { 1, 3, 10, 1_000, Integer.MAX_VALUE }) {
                assertEquals(plain.top(p, k), fast.top(p, k), "top " + k + " for \"" + p + "\"");
            }
        }
    }

    @Test
    void both_versions_agree_on_every_prefix_of_every_state() throws Exception {
        List<Term> states = Terms.parse(java.nio.file.Files.readString(java.nio.file.Path.of("data/us-states.txt")));
        SortedAutocomplete fast = new SortedAutocomplete(states);
        ScanningAutocomplete plain = new ScanningAutocomplete(states);

        for (Term state : states) {
            for (int length = 0; length <= state.text().length() + 1; length++) {
                String p = (state.text() + "!").substring(0, length);
                assertEquals(plain.all(p), fast.all(p), "\"" + p + "\"");
            }
        }
    }
}

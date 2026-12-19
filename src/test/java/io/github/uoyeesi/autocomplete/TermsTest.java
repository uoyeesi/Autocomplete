package io.github.uoyeesi.autocomplete;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class TermsTest {

    @Test
    void the_states_file_holds_the_50_states_and_their_2020_populations() throws Exception {
        List<Term> states = Terms.parse(Files.readString(Path.of("data/us-states.txt")));

        assertEquals(50, states.size());
        assertEquals(50, states.stream().map(Term::key).distinct().count());
        // The 2020 Census counted 331,449,281 people, 689,545 of them in the District of Columbia.
        assertEquals(331_449_281L - 689_545L, states.stream().mapToLong(Term::weight).sum());
        assertTrue(states.contains(new Term("California", 39_538_223)));
        assertTrue(states.contains(new Term("Wyoming", 576_851)));
    }

    @Test
    void text_keeps_its_spaces_and_comments_and_blank_lines_are_skipped() {
        List<Term> terms = Terms.parse("# a comment\n\n  10\tNew York  \r\n5\tRhode Island\n");

        assertEquals(List.of(new Term("New York", 10), new Term("Rhode Island", 5)), terms);
    }

    @Test
    void a_badly_written_line_is_named_with_its_number() {
        String[][] cases = {
            { "1\tA\nB", "Line 2: expected the weight, a tab, then the text, but there is no tab." },
            { "lots\tA", "Line 1: the weight must be a whole number, not \"lots\"." },
            { "# x\n-4\tA", "Line 2: the weight cannot be negative." },
            { "1\tA\n\n7\t   ", "Line 3: there is no text after the tab." },
        };
        for (String[] c : cases) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> Terms.parse(c[0]));
            assertEquals(c[1], e.getMessage());
        }
    }

    @Test
    void made_up_terms_are_the_same_for_the_same_seed() {
        List<Term> first = Terms.random(500, 9);

        assertEquals(first, Terms.random(500, 9));
        assertEquals(500, first.size());
        for (Term term : first) {
            assertTrue(term.text().matches("[a-z]{2,10}"), term.text());
            assertTrue(term.weight() >= 1, term.toString());
        }
        assertThrows(IllegalArgumentException.class, () -> Terms.random(-1, 0));
    }

    @Test
    void made_up_terms_are_never_blank_even_when_spaces_are_allowed() {
        for (Term term : Terms.random(5_000, 1, " a")) {
            assertTrue(!term.text().isBlank(), "\"" + term.text() + "\"");
        }
        assertThrows(IllegalArgumentException.class, () -> Terms.random(1, 0, "  "));
    }
}

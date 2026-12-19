package io.github.uoyeesi.autocomplete;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * What every version must do, checked on the 50 states. Each version has a test
 * class that extends this one and says how to make it.
 */
abstract class AutocompleteContract {

    abstract Autocomplete make(List<Term> terms);

    private final Autocomplete states;

    AutocompleteContract() {
        try {
            states = make(Terms.parse(Files.readString(Path.of("data/us-states.txt"))));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<String> texts(List<Term> terms) {
        return terms.stream().map(Term::text).toList();
    }

    @Test
    void it_finds_every_term_with_the_prefix_heaviest_first() {
        assertEquals(4, states.count("New"));
        assertEquals(List.of("New York", "New Jersey", "New Mexico", "New Hampshire"), texts(states.all("New")));
    }

    @Test
    void capitals_make_no_difference() {
        assertEquals(texts(states.all("New")), texts(states.all("nEW")));
        assertEquals(texts(states.all("new")), texts(states.all("NEW")));
    }

    @Test
    void a_space_is_part_of_the_prefix() {
        assertEquals(List.of("North Carolina", "North Dakota"), texts(states.all("north ")));
        assertEquals(List.of("New York", "New Jersey", "New Mexico", "New Hampshire"), texts(states.all("new ")));
        assertEquals(0, states.count("   "));
    }

    @Test
    void top_k_keeps_only_the_heaviest() {
        assertEquals(List.of("Michigan", "Massachusetts"), texts(states.top("M", 2)));
        assertEquals(8, states.count("M"));
        assertEquals(List.of(), states.top("M", 0));
        assertEquals(8, states.top("M", 100).size());
    }

    @Test
    void an_empty_prefix_matches_every_state() {
        assertEquals(50, states.count(""));
        assertEquals(List.of("California", "Texas", "Florida"), texts(states.top("", 3)));
        assertEquals("Wyoming", states.all("").get(49).text());
    }

    @Test
    void a_whole_name_matches_itself_and_longer_names_starting_with_it() {
        assertEquals(List.of("Virginia"), texts(states.all("virginia")));
        assertEquals(List.of("Kansas"), texts(states.all("kansas")));
        assertEquals(List.of("Arkansas"), texts(states.all("arkansas")));
    }

    @Test
    void a_prefix_that_matches_nothing_finds_nothing() {
        for (String prefix : new String[] { "x", "Zz", "Ohioo", "Wyomingg", "0", "!" }) {
            assertEquals(0, states.count(prefix), prefix);
            assertEquals(List.of(), states.all(prefix), prefix);
        }
    }

    @Test
    void the_first_and_last_terms_alphabetically_are_found() {
        assertEquals(List.of("Alabama", "Alaska"), texts(states.all("ala")));
        assertEquals(List.of("Wyoming"), texts(states.all("wy")));
    }

    @Test
    void with_no_terms_at_all_nothing_matches() {
        Autocomplete empty = make(List.of());

        assertEquals(0, empty.count(""));
        assertEquals(List.of(), empty.all(""));
    }

    @Test
    void the_same_text_twice_is_two_terms() {
        Autocomplete twice = make(List.of(new Term("Ohio", 3), new Term("Ohio", 7), new Term("ohio", 5)));

        assertEquals(3, twice.count("oh"));
        assertEquals(List.of(7L, 5L, 3L), twice.all("OH").stream().map(Term::weight).toList());
    }

    @Test
    void the_suggestions_cannot_be_changed_by_whoever_receives_them() {
        List<Term> found = states.all("new");

        assertThrows(UnsupportedOperationException.class, () -> found.add(new Term("New Atlantis", 1)));
        assertTrue(states.count("new") == 4);
    }

    @Test
    void a_missing_prefix_or_a_negative_count_is_refused() {
        assertThrows(IllegalArgumentException.class, () -> states.count(null));
        assertThrows(IllegalArgumentException.class, () -> states.top("a", -1));
    }
}

package io.github.uoyeesi.autocomplete;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class MainTest {

    private final ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errBytes = new ByteArrayOutputStream();

    private int run(String typed, String... args) {
        outBytes.reset();
        errBytes.reset();
        return Main.run(args, new ByteArrayInputStream(typed.getBytes(Charset.defaultCharset())),
            new PrintStream(outBytes, true, StandardCharsets.UTF_8), new PrintStream(errBytes, true, StandardCharsets.UTF_8));
    }

    // What was printed, with every line ending as \n. Windows ends lines with \r\n; these tests check the words.
    private String out() {
        return outBytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private String err() {
        return errBytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    @Test
    void it_looks_up_one_prefix() {
        assertEquals(0, run("", "data/us-states.txt", "--prefix", "new"));

        assertTrue(out().startsWith("50 terms, sorted in "), out());
        assertTrue(out().contains("""
            "new": 4 matches, heaviest first:
              20,201,249  New York
               9,288,994  New Jersey
               2,117,522  New Mexico
               1,377,529  New Hampshire
            """), out());
        assertEquals("", err());
    }

    @Test
    void k_limits_the_suggestions_and_says_so() {
        run("", "data/us-states.txt", "2", "--prefix", "m");

        assertTrue(out().contains("\"m\": 8 matches, the 2 heaviest:\n  10,077,331  Michigan\n   7,029,917  Massachusetts\n"), out());
    }

    @Test
    void it_answers_prefixes_as_they_are_typed_until_an_empty_line() {
        assertEquals(0, run("ohio\nzz\n\nnew\n", "data/us-states.txt"));

        assertTrue(out().contains("> \"ohio\": 1 match, heaviest first:\n  11,799,448  Ohio\n"), out());
        assertTrue(out().contains("> \"zz\": 0 matches\n> "), out());
        assertTrue(!out().contains("\"new\""), "it stopped at the empty line:\n" + out());
    }

    @Test
    void it_stops_at_the_end_of_the_input_too() {
        assertEquals(0, run("ohio", "data/us-states.txt"));

        assertTrue(out().contains("Ohio"), out());
    }

    @Test
    void compare_times_both_versions_and_finds_them_in_agreement() {
        assertEquals(0, run("", "--random", "20000", "--compare"));

        assertTrue(out().startsWith("20,000 terms, sorted in "), out());
        assertTrue(out().contains("1,000 lookups of up to 5 suggestions each"), out());
        assertTrue(out().contains("binary searches"), out());
        assertTrue(out().contains("checking every term"), out());
        assertTrue(out().contains("Both found the same suggestions for every prefix."), out());
    }

    @Test
    void every_line_ends_the_same_way() {
        run("", "data/us-states.txt", "--prefix", "new");
        String raw = outBytes.toString(StandardCharsets.UTF_8);

        String withoutTheComputersEnding = raw.replace(System.lineSeparator(), "");
        assertEquals(-1, withoutTheComputersEnding.indexOf('\n'), "a line ended differently from the rest");
        assertEquals(-1, withoutTheComputersEnding.indexOf('\r'), "a line ended differently from the rest");
    }

    @Test
    void mistakes_are_explained() {
        assertEquals(2, run(""));
        assertTrue(err().startsWith("Give either a file of terms or --random, not both or neither."), err());

        assertEquals(2, run("", "missing.txt"));
        assertTrue(err().startsWith("There is no file at missing.txt."), err());

        assertEquals(2, run("", "--random", "lots"));
        assertTrue(err().startsWith("That is not a whole number: \"lots\""), err());

        assertEquals(2, run("", "data/us-states.txt", "-3"));
        assertTrue(err().startsWith("k cannot be negative."), err());

        assertEquals(2, run("", "--random", "10", "--compare", "--prefix", "a"));
        assertTrue(err().startsWith("Use --compare or --prefix, not both."), err());

        assertEquals(2, run("", "--prefix"));
        assertTrue(err().startsWith("--prefix needs a value after it."), err());
        assertTrue(err().contains("Usage:"), err());
    }
}

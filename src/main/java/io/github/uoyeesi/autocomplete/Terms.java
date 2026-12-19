package io.github.uoyeesi.autocomplete;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/** Where terms come from: a data file, or made up at random for timing. */
public final class Terms {

    private Terms() {
    }

    /**
     * Reads terms written one per line: the weight, a tab, then the text. The
     * text runs to the end of the line, spaces included. Blank lines and lines
     * starting with # are skipped.
     *
     * <pre>
     *   # The 50 U.S. states
     *   39538223	California
     *   20201249	New York
     * </pre>
     */
    public static List<Term> parse(String contents) {
        List<Term> terms = new ArrayList<>();
        String[] lines = contents.split("\\R", -1);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].isBlank() || lines[i].strip().startsWith("#")) {
                continue;
            }
            // Trim only the start for now: trimming the end too would remove a tab with nothing after it.
            String line = lines[i].stripLeading();
            int number = i + 1;
            int tab = line.indexOf('\t');
            if (tab < 0) {
                throw new IllegalArgumentException("Line " + number + ": expected the weight, a tab, then the text, but there is no tab.");
            }
            String weight = line.substring(0, tab).strip();
            String text = line.substring(tab + 1).strip();
            long value;
            try {
                value = Long.parseLong(weight);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Line " + number + ": the weight must be a whole number, not \"" + weight + "\".");
            }
            if (value < 0) {
                throw new IllegalArgumentException("Line " + number + ": the weight cannot be negative.");
            }
            if (text.isEmpty()) {
                throw new IllegalArgumentException("Line " + number + ": there is no text after the tab.");
            }
            terms.add(new Term(text, value));
        }
        return terms;
    }

    /**
     * Made-up terms for timing: random words of two to ten letters, with random
     * weights, never blank. The same seed always gives the same terms. Letters are
     * drawn from {@code alphabet}; a short alphabet gives many shared prefixes.
     */
    public static List<Term> random(int count, long seed, String alphabet) {
        if (count < 0) {
            throw new IllegalArgumentException("Cannot make fewer than no terms: " + count);
        }
        if (alphabet.isBlank()) {
            throw new IllegalArgumentException("The alphabet needs at least one letter that is not a space.");
        }
        SplittableRandom random = new SplittableRandom(seed);
        List<Term> terms = new ArrayList<>(count);
        StringBuilder word = new StringBuilder();
        for (int i = 0; i < count; i++) {
            // An alphabet with a space in it can make a word of only spaces, which is not a term. Try again.
            do {
                word.setLength(0);
                int length = 2 + random.nextInt(9);
                for (int j = 0; j < length; j++) {
                    word.append(alphabet.charAt(random.nextInt(alphabet.length())));
                }
            } while (word.toString().isBlank());
            terms.add(new Term(word.toString(), random.nextLong(1, 1_000_000_000)));
        }
        return terms;
    }

    /** Made-up terms from the 26 lower-case letters. */
    public static List<Term> random(int count, long seed) {
        return random(count, seed, "abcdefghijklmnopqrstuvwxyz");
    }
}

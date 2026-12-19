package io.github.uoyeesi.autocomplete;

import java.util.Comparator;
import java.util.Locale;
import java.util.Objects;

/**
 * Something that can be suggested, and how heavily to weigh it: a place and its
 * population, or a search and how often people make it.
 *
 * <p>Matching ignores capitals. Each term keeps a lower-case copy of its text,
 * its key, worked out once when the term is made, and is sorted and matched by
 * that. A term never changes once made.
 */
public final class Term {

    private final String text;
    private final long weight;
    private final String key;

    /**
     * @param text   what is shown, such as "New York"
     * @param weight how important it is: heavier terms are suggested first
     */
    public Term(String text, long weight) {
        this(checked(text, weight), weight, toKey(text));
    }

    private Term(String text, long weight, String key) {
        this.text = text;
        this.weight = weight;
        this.key = key;
    }

    private static String checked(String text, long weight) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("A term needs some text.");
        }
        if (weight < 0) {
            throw new IllegalArgumentException("A weight cannot be negative: " + weight + " for \"" + text + "\".");
        }
        return text;
    }

    /**
     * A stand-in term to search with. Unlike a real term, its text may be blank,
     * because someone may type a space or two before anything else.
     */
    static Term probe(String prefix) {
        return new Term(prefix, 0, toKey(prefix));
    }

    /** What is shown. */
    public String text() {
        return text;
    }

    /** How important the term is. */
    public long weight() {
        return weight;
    }

    /** The text in lower case, as it is sorted and matched. */
    public String key() {
        return key;
    }

    /** How any text, a prefix included, is turned into a key. */
    static String toKey(String text) {
        return text.toLowerCase(Locale.ROOT);
    }

    /**
     * Alphabetical order of the keys. Terms that share a prefix end up next to
     * each other in this order, which is what makes the binary search possible.
     * Ties go by the original text, so the order never depends on input order.
     */
    public static final Comparator<Term> ALPHABETICAL =
        Comparator.comparing(Term::key).thenComparing(Term::text).thenComparingLong(Term::weight);

    /** Heaviest first. Ties go alphabetically, so the order never depends on input order. */
    public static final Comparator<Term> HEAVIEST_FIRST =
        Comparator.comparingLong(Term::weight).reversed().thenComparing(ALPHABETICAL);

    /**
     * Compares only the first {@code length} characters of the keys. Two terms
     * are equal under it when they start the same way. It agrees with
     * {@link #ALPHABETICAL}: a term that sorts earlier never compares later here.
     */
    public static Comparator<Term> byPrefix(int length) {
        if (length < 0) {
            throw new IllegalArgumentException("A prefix cannot be shorter than nothing: " + length);
        }
        return (a, b) -> comparePrefixes(a.key, b.key, length);
    }

    // The same as comparing the first `length` characters of each, without making new strings.
    static int comparePrefixes(String x, String y, int length) {
        int shared = Math.min(length, Math.min(x.length(), y.length()));
        for (int i = 0; i < shared; i++) {
            int difference = Character.compare(x.charAt(i), y.charAt(i));
            if (difference != 0) {
                return difference;
            }
        }
        return Integer.compare(Math.min(length, x.length()), Math.min(length, y.length()));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Term term && term.weight == weight && term.text.equals(text);
    }

    @Override
    public int hashCode() {
        return Objects.hash(text, weight);
    }

    @Override
    public String toString() {
        return text + " (" + weight + ")";
    }
}

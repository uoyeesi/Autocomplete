package io.github.uoyeesi.autocomplete;

import java.util.List;

/**
 * Suggestions for what someone has started to type: every term whose text
 * begins with the prefix, ignoring capitals, heaviest first.
 */
public interface Autocomplete {

    /** How many terms begin with the prefix. An empty prefix matches every term. */
    int count(String prefix);

    /** The {@code k} heaviest terms that begin with the prefix, heaviest first. Fewer if fewer match. */
    List<Term> top(String prefix, int k);

    /** Every term that begins with the prefix, heaviest first. */
    default List<Term> all(String prefix) {
        return top(prefix, Integer.MAX_VALUE);
    }
}

package io.github.uoyeesi.autocomplete;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * The fast version. The terms are sorted alphabetically once, up front. After
 * that, all the terms that share a prefix sit next to each other, so finding
 * them means finding where that block starts and ends: two binary searches.
 *
 * <p>The heaviest terms in the block are then pulled out one at a time with a
 * {@link HeaviestInRange} tree, without looking at the rest of the block. So a
 * short prefix that matches thousands of terms costs no more than a long one.
 */
public final class SortedAutocomplete implements Autocomplete {

    private final Term[] terms;
    private final HeaviestInRange heaviest;

    public SortedAutocomplete(Collection<Term> terms) {
        this.terms = terms.toArray(new Term[0]);
        Arrays.sort(this.terms, Term.ALPHABETICAL);
        this.heaviest = new HeaviestInRange(this.terms);
    }

    /** Where the block of terms beginning with the prefix starts and ends, inclusive. Both -1 when there is none. */
    record Block(int first, int last) {
        int size() {
            return first < 0 ? 0 : last - first + 1;
        }
    }

    Block block(String prefix) {
        checkPrefix(prefix);
        if (terms.length == 0) {
            return new Block(-1, -1);
        }
        if (prefix.isEmpty()) {
            return new Block(0, terms.length - 1);
        }
        Term probe = Term.probe(prefix);
        Comparator<Term> order = Term.byPrefix(probe.key().length());
        int first = BinarySearch.firstIndexOf(terms, probe, order);
        if (first < 0) {
            return new Block(-1, -1);
        }
        return new Block(first, BinarySearch.lastIndexOf(terms, probe, order));
    }

    @Override
    public int count(String prefix) {
        return block(prefix).size();
    }

    /** A stretch of the sorted list still to pick from, and the position of its heaviest term. */
    private record Stretch(int lo, int hi, int best) {
    }

    @Override
    public List<Term> top(String prefix, int k) {
        checkK(k);
        Block block = block(prefix);
        if (block.size() == 0 || k == 0) {
            return List.of();
        }
        // Take the heaviest term of the whole block, then split the block around it:
        // the heaviest of what is left is the heaviest of one of the two halves. A queue
        // keeps the stretches in order of their heaviest term, so each next pick is right.
        PriorityQueue<Stretch> stretches = new PriorityQueue<>(
            (a, b) -> Term.HEAVIEST_FIRST.compare(terms[a.best()], terms[b.best()]));
        stretches.add(stretch(block.first(), block.last()));
        List<Term> picked = new ArrayList<>(Math.min(k, block.size()));
        while (picked.size() < k && !stretches.isEmpty()) {
            Stretch s = stretches.remove();
            picked.add(terms[s.best()]);
            if (s.best() > s.lo()) {
                stretches.add(stretch(s.lo(), s.best() - 1));
            }
            if (s.best() < s.hi()) {
                stretches.add(stretch(s.best() + 1, s.hi()));
            }
        }
        return List.copyOf(picked);
    }

    private Stretch stretch(int lo, int hi) {
        return new Stretch(lo, hi, heaviest.heaviest(lo, hi));
    }

    static void checkPrefix(String prefix) {
        if (prefix == null) {
            throw new IllegalArgumentException("The prefix cannot be null. Use \"\" to match everything.");
        }
    }

    static void checkK(int k) {
        if (k < 0) {
            throw new IllegalArgumentException("Cannot ask for fewer than no suggestions: " + k);
        }
    }
}

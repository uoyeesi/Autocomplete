package io.github.uoyeesi.autocomplete;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * The plain version: it looks at every term, every time. It is simple enough to
 * trust by reading it, so the tests hold the fast version to its answers, and
 * {@code --compare} shows what the binary searches save.
 */
public final class ScanningAutocomplete implements Autocomplete {

    private final List<Term> terms;

    public ScanningAutocomplete(Collection<Term> terms) {
        this.terms = List.copyOf(terms);
    }

    @Override
    public int count(String prefix) {
        SortedAutocomplete.checkPrefix(prefix);
        String key = Term.toKey(prefix);
        int count = 0;
        for (Term term : terms) {
            if (term.key().startsWith(key)) {
                count++;
            }
        }
        return count;
    }

    @Override
    public List<Term> top(String prefix, int k) {
        SortedAutocomplete.checkPrefix(prefix);
        SortedAutocomplete.checkK(k);
        String key = Term.toKey(prefix);
        List<Term> matches = new ArrayList<>();
        for (Term term : terms) {
            if (term.key().startsWith(key)) {
                matches.add(term);
            }
        }
        matches.sort(Term.HEAVIEST_FIRST);
        return List.copyOf(matches.subList(0, Math.min(k, matches.size())));
    }
}

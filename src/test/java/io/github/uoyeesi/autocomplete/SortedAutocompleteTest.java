package io.github.uoyeesi.autocomplete;

import java.util.List;

/** The binary-search version, held to the rules in {@link AutocompleteContract}. */
class SortedAutocompleteTest extends AutocompleteContract {

    @Override
    Autocomplete make(List<Term> terms) {
        return new SortedAutocomplete(terms);
    }
}

package io.github.uoyeesi.autocomplete;

import java.util.List;

/** The version that checks every term, held to the rules in {@link AutocompleteContract}. */
class ScanningAutocompleteTest extends AutocompleteContract {

    @Override
    Autocomplete make(List<Term> terms) {
        return new ScanningAutocomplete(terms);
    }
}

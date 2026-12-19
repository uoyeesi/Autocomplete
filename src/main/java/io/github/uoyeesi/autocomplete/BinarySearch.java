package io.github.uoyeesi.autocomplete;

import java.util.Comparator;

/**
 * Finds where a run of equal items starts and ends in a sorted array.
 *
 * <p>Each search halves the part of the array still in question at every step,
 * so it needs about log2(n) comparisons however many items match: about 20 for a
 * million. An ordinary binary search stops at whichever match it meets first;
 * these keep going, one to the left and one to the right, to find the ends.
 */
public final class BinarySearch {

    private BinarySearch() {
    }

    /** The index of the first item equal to {@code key} under {@code order}, or -1 if there is none. */
    public static <T> int firstIndexOf(T[] items, T key, Comparator<? super T> order) {
        int lo = 0;
        int hi = items.length - 1;
        int found = -1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            int c = order.compare(key, items[mid]);
            if (c < 0) {
                hi = mid - 1;
            } else if (c > 0) {
                lo = mid + 1;
            } else {
                found = mid;
                hi = mid - 1;   // a match: there may be another further left
            }
        }
        return found;
    }

    /** The index of the last item equal to {@code key} under {@code order}, or -1 if there is none. */
    public static <T> int lastIndexOf(T[] items, T key, Comparator<? super T> order) {
        int lo = 0;
        int hi = items.length - 1;
        int found = -1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            int c = order.compare(key, items[mid]);
            if (c < 0) {
                hi = mid - 1;
            } else if (c > 0) {
                lo = mid + 1;
            } else {
                found = mid;
                lo = mid + 1;   // a match: there may be another further right
            }
        }
        return found;
    }
}

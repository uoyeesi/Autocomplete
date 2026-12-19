package io.github.uoyeesi.autocomplete;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Comparator;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class BinarySearchTest {

    private static final Comparator<Integer> NUMBERS = Comparator.naturalOrder();

    @Test
    void it_finds_both_ends_of_a_run_of_equal_items() {
        Integer[] items = { 1, 3, 3, 3, 5, 7, 7, 9 };

        assertEquals(1, BinarySearch.firstIndexOf(items, 3, NUMBERS));
        assertEquals(3, BinarySearch.lastIndexOf(items, 3, NUMBERS));
        assertEquals(5, BinarySearch.firstIndexOf(items, 7, NUMBERS));
        assertEquals(6, BinarySearch.lastIndexOf(items, 7, NUMBERS));
        assertEquals(0, BinarySearch.firstIndexOf(items, 1, NUMBERS));
        assertEquals(7, BinarySearch.lastIndexOf(items, 9, NUMBERS));
    }

    @Test
    void it_says_minus_one_when_nothing_matches() {
        Integer[] items = { 1, 3, 5 };

        assertEquals(-1, BinarySearch.firstIndexOf(items, 4, NUMBERS));
        assertEquals(-1, BinarySearch.lastIndexOf(items, 0, NUMBERS));
        assertEquals(-1, BinarySearch.firstIndexOf(items, 6, NUMBERS));
        assertEquals(-1, BinarySearch.firstIndexOf(new Integer[0], 1, NUMBERS));
    }

    @Test
    void when_every_item_matches_it_finds_the_very_ends() {
        Integer[] items = { 2, 2, 2, 2, 2 };

        assertEquals(0, BinarySearch.firstIndexOf(items, 2, NUMBERS));
        assertEquals(4, BinarySearch.lastIndexOf(items, 2, NUMBERS));
    }

    @Test
    void it_agrees_with_looking_at_every_item_on_thousands_of_random_arrays() {
        SplittableRandom random = new SplittableRandom(5);
        for (int round = 0; round < 5_000; round++) {
            Integer[] items = new Integer[random.nextInt(40)];
            for (int i = 0; i < items.length; i++) {
                items[i] = random.nextInt(10);
            }
            Arrays.sort(items);
            int key = random.nextInt(-1, 11);
            int first = -1;
            int last = -1;
            for (int i = 0; i < items.length; i++) {
                if (items[i] == key) {
                    if (first < 0) {
                        first = i;
                    }
                    last = i;
                }
            }
            assertEquals(first, BinarySearch.firstIndexOf(items, key, NUMBERS), Arrays.toString(items) + " " + key);
            assertEquals(last, BinarySearch.lastIndexOf(items, key, NUMBERS), Arrays.toString(items) + " " + key);
        }
    }
}

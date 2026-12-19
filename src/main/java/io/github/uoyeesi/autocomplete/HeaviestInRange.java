package io.github.uoyeesi.autocomplete;

/**
 * Answers "which term is heaviest between positions lo and hi?" for any stretch
 * of a list, in about log2(n) steps, after one pass to build it.
 *
 * <p>It is a segment tree: a complete binary tree over the list, where each node
 * holds the position of the heaviest term below it. A stretch of the list is
 * covered by at most two nodes per level, so a question looks at no more than
 * about 2 × log2(n) of them. Between equal weights, the earlier position wins,
 * which in an alphabetical list is the term that comes first.
 */
final class HeaviestInRange {

    private final Term[] terms;
    private final int n;
    private final int[] tree;   // tree[n + i] is position i; tree[j] is the better of tree[2j] and tree[2j + 1]

    HeaviestInRange(Term[] terms) {
        this.terms = terms;
        this.n = terms.length;
        this.tree = new int[2 * n];
        for (int i = 0; i < n; i++) {
            tree[n + i] = i;
        }
        for (int j = n - 1; j >= 1; j--) {
            tree[j] = better(tree[2 * j], tree[2 * j + 1]);
        }
    }

    /** The position of the heaviest term from {@code lo} to {@code hi}, both included. */
    int heaviest(int lo, int hi) {
        if (lo < 0 || hi >= n || lo > hi) {
            throw new IllegalArgumentException("No stretch from " + lo + " to " + hi + " in a list of " + n + ".");
        }
        int best = -1;
        int left = lo + n;
        int right = hi + n + 1;     // one past the end
        while (left < right) {
            if ((left & 1) == 1) {
                best = better(best, tree[left++]);
            }
            if ((right & 1) == 1) {
                best = better(best, tree[--right]);
            }
            left >>= 1;
            right >>= 1;
        }
        return best;
    }

    // The heavier of two positions; the earlier one when they weigh the same. -1 means none.
    private int better(int a, int b) {
        if (a < 0) {
            return b;
        }
        if (b < 0) {
            return a;
        }
        long wa = terms[a].weight();
        long wb = terms[b].weight();
        if (wa != wb) {
            return wa > wb ? a : b;
        }
        return Math.min(a, b);
    }
}

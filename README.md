# Autocomplete

[![Build and test](https://github.com/uoyeesi/Autocomplete/actions/workflows/ci.yml/badge.svg)](https://github.com/uoyeesi/Autocomplete/actions/workflows/ci.yml)

Type the start of a word and get the terms that begin with it, heaviest first, as a search box does. The terms are sorted once; after that, two binary searches find the matches, and a range-maximum tree picks out the heaviest of them. In Java.

There is an interactive version on my website, with the 50 U.S. states: [Autocomplete](https://uoyeesi.github.io/projects/autocomplete/index.html).

## What it does

```
> java -jar target/autocomplete.jar data/us-states.txt 3
50 terms, sorted in 0.00 s
Type the start of a term and press Enter. An empty line stops.
> new
"new": 4 matches, the 3 heaviest:
  20,201,249  New York
   9,288,994  New Jersey
   2,117,522  New Mexico
> m
"m": 8 matches, the 3 heaviest:
  10,077,331  Michigan
   7,029,917  Massachusetts
   6,177,224  Maryland
```

Each term has a weight. Here it is the state's population in the 2020 Census; in a search box it would be how often people search for it. Matching ignores capitals.

A data file has one term per line: the weight, a tab, then the text. `data/us-states.txt` holds the 50 states. Any file in that form works.

## Run it

You need Java 21 or newer and Maven 3.9 or newer. Open a new terminal after installing each, so it is found.

- **Java.** On Windows: `winget install EclipseAdoptium.Temurin.21.JDK`
- **Maven.** Download the binary zip from [maven.apache.org](https://maven.apache.org/download.cgi), unzip it, and add its `bin` folder to your PATH. The [installation page](https://maven.apache.org/install.html) has the steps.

Then, from this folder:

```
mvn verify
java -jar target/autocomplete.jar data/us-states.txt
```

`mvn verify` compiles the code, runs the tests and builds `target/autocomplete.jar`.

**With Java alone**, the program still compiles and runs; only the tests need Maven. On Windows:

```
javac -d out src\main\java\io\github\uoyeesi\autocomplete\*.java
java -cp out io.github.uoyeesi.autocomplete.Main data/us-states.txt
```

| Argument | What it does |
| --- | --- |
| `FILE` | The terms to suggest from. |
| `--random N` | Instead of a file, N made-up terms, for timing. |
| `k` | How many suggestions to show for each prefix. Default 5. |
| `--prefix P` | Looks up one prefix and stops. Without it, type prefixes one at a time; an empty line stops. |
| `--seed S` | Where the made-up terms and lookups start. Default 1. |
| `--compare` | Times 1,000 lookups both ways, with the binary searches and by checking every term, and checks they agree. |

## How it works

**Sorting puts the matches together.** The terms are sorted alphabetically once, up front. After that, every term that starts with a given prefix sits in one unbroken block of the list.

**Two binary searches find the block.** One finds its first term and one its last. Each halves the part of the list still in question at every step, so a million terms take about 20 steps each, however many terms match.

**A range-maximum tree picks the heaviest.** Finding the block is fast, but a short prefix can match tens of thousands of terms, and looking at all of them to find the five heaviest would undo the saving. So a segment tree is built over the sorted list once. It answers "which term is heaviest between here and there?" in about 20 steps. The heaviest term of the block is picked, the block is split around it, and the next heaviest is the heaviest of one of the two halves. Five suggestions take about five such questions, whatever the size of the block.

The demo on my website does what the original did at this point: it sorts the whole block by weight. The tree is the improvement, and it is what keeps the lookup time flat below.

## How much it saves

`--compare` times 1,000 lookups, each the first one to three letters of a random term, as people type them:

| Terms | Binary searches and the tree | Checking every term | |
| --- | --- | --- | --- |
| 10,000 | 0.04 s | 0.24 s | 7 times faster |
| 100,000 | 0.05 s | 1.20 s | 22 times faster |
| 1,000,000 | 0.06 s | 12.56 s | 200 times faster |

The left column barely grows. Most of its time is Java warming up: the steps a lookup takes hardly change between ten thousand terms and a million.

```
> java -jar target/autocomplete.jar --random 1000000 --compare
1,000,000 terms, sorted in 1.71 s

1,000 lookups of up to 5 suggestions each

binary searches          0.061 s
checking every term     12.558 s
Both found the same suggestions for every prefix.
```

Before the tree, this version looked at the whole block, and at a million terms it was only 7 times faster than checking every term.

## Decisions worth pointing out

- **The binary searches keep going after a match.** An ordinary binary search stops at whichever match it meets. These need the ends of the block, so after a match one keeps looking left and the other right.
- **Comparing by prefix agrees with alphabetical order.** The searches compare only the first few letters, and that comparison never contradicts the sort. If it did, the matches would not form one block. A test checks that on 20,000 random pairs.
- **Each term works out its lower-case key once,** when it is made. Sorting a million terms makes tens of millions of comparisons, and lower-casing on each one would dominate the time.
- **Ties never depend on input order.** Between terms of equal weight, the one that comes first alphabetically comes first. The tree follows the same rule, and a test with only three different weights checks it.
- **The plain version is the reference.** Checking every term is simple enough to trust by reading it, so the fast version is tested against it.

## Tests

```
mvn test
```

| Tests | What they check |
| --- | --- |
| `AutocompleteContract` | What both versions must do on the 50 states: capitals, spaces, the top k, empty and unmatched prefixes, and the first and last terms. It runs twice, through `SortedAutocompleteTest` and `ScanningAutocompleteTest`. |
| `AgreementTest` | Both versions answer 3,000 random prefixes over 20,000 random terms, every prefix of every state, and a list where weights tie constantly. They must agree every time. |
| `BinarySearchTest` | Both ends of a run of equal items, on 5,000 random arrays, against looking at every item. |
| `HeaviestInRangeTest` | The tree's answer for every stretch of 300 random lists, against looking at every term. |
| `TermTest` | The three orders, and that the prefix order agrees with the alphabetical one. |
| `TermsTest` | The data file: 50 states adding up to the 2020 total less the District of Columbia, and lines written wrongly. |
| `MainTest` | What the program prints, and how it explains a mistake. |

The build treats every compiler warning as an error. The same build runs on every push, in GitHub Actions, on Linux and on Windows.

## How it is put together

| File | What it is for |
| --- | --- |
| `Term.java` | One term: its text, weight and lower-case key, and the three orders. |
| `BinarySearch.java` | Finding the first and last of a run of equal items. |
| `HeaviestInRange.java` | The range-maximum tree. |
| `Autocomplete.java` | The questions both versions answer. |
| `SortedAutocomplete.java` | The fast version. |
| `ScanningAutocomplete.java` | The plain version, which checks every term. |
| `Terms.java` | Reading a data file, and making up terms for timing. |
| `Main.java` | The command line. |

## Limits

- The list is fixed once made. Adding a term means sorting again; a tree of prefixes, a trie, would take additions as they come.
- Matching is by prefix only: "york" does not find "New York".
- Capitals are ignored by lower-casing, which suits English. Some languages need more than that to compare words the way their readers expect.

## Data

The state populations are the resident populations counted by the U.S. Census Bureau in the 2020 Census.

## Licence

MIT. See [LICENSE](LICENSE).

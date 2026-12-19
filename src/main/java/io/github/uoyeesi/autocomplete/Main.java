package io.github.uoyeesi.autocomplete;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.SplittableRandom;

/**
 * Suggests terms from the command line.
 *
 * <pre>
 *   java -jar target/autocomplete.jar data/us-states.txt
 *   java -jar target/autocomplete.jar data/us-states.txt --prefix new
 *   java -jar target/autocomplete.jar --random 1000000 --compare
 * </pre>
 */
public final class Main {

    static final String USAGE = """
        Usage: java -jar autocomplete.jar FILE [k] [options]
               java -jar autocomplete.jar --random N [k] [options]

          FILE          terms, one per line: the weight, a tab, then the text
          --random N    instead of a file, N made-up terms
          k             how many suggestions to show for each prefix (default 5)
          --prefix P    look up one prefix and stop; without it, type a prefix
                        and press Enter, as many times as you like, and an empty
                        line to stop
          --seed S      where the made-up terms and lookups start (default 1)
          --compare     time 1,000 lookups with the binary searches and by
                        checking every term, and check they agree
        """;

    static final int LOOKUPS = 1_000;

    private Main() {
    }

    public static void main(String[] args) {
        System.exit(run(args, System.in, System.out, System.err));
    }

    /** Does the work of {@link #main}. Returns 0 when all went well, 1 if the two versions disagree, 2 for a mistake in the arguments. */
    static int run(String[] args, InputStream in, PrintStream out, PrintStream err) {
        String file = null;
        Integer random = null;
        Integer k = null;
        String prefix = null;
        long seed = 1;
        boolean compare = false;
        List<Term> terms;

        try {
            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                switch (arg) {
                    case "--help", "-h" -> {
                        out.print(USAGE);
                        return 0;
                    }
                    case "--compare" -> compare = true;
                    case "--random" -> random = count(value(args, ++i, arg), arg);
                    case "--prefix" -> prefix = value(args, ++i, arg);
                    case "--seed" -> seed = Long.parseLong(value(args, ++i, arg));
                    default -> {
                        if (arg.startsWith("--")) {
                            throw new IllegalArgumentException("Unexpected argument: " + arg);
                        } else if (file == null && random == null && k == null && !looksLikeANumber(arg)) {
                            file = arg;
                        } else if (k == null) {
                            k = count(arg, "k");
                        } else {
                            throw new IllegalArgumentException("Unexpected argument: " + arg);
                        }
                    }
                }
            }
            if ((file == null) == (random == null)) {
                throw new IllegalArgumentException("Give either a file of terms or --random, not both or neither.");
            }
            if (compare && prefix != null) {
                throw new IllegalArgumentException("Use --compare or --prefix, not both.");
            }
            terms = file != null ? Terms.parse(read(file)) : Terms.random(random, seed);
        } catch (NumberFormatException e) {
            err.println("That is not a whole number: " + e.getMessage().replaceFirst("^For input string: ", ""));
            err.print(USAGE);
            return 2;
        } catch (IllegalArgumentException e) {
            err.println(e.getMessage());
            err.print(USAGE);
            return 2;
        }

        int show = k == null ? 5 : k;
        long started = System.nanoTime();
        SortedAutocomplete fast = new SortedAutocomplete(terms);
        double sortSeconds = (System.nanoTime() - started) / 1e9;
        out.printf(Locale.ROOT, "%,d terms, sorted in %.2f s%n", terms.size(), sortSeconds);

        if (compare) {
            return compare(terms, fast, show, seed, out);
        }
        if (prefix != null) {
            out.println();
            print(fast, prefix, show, out);
            return 0;
        }
        out.println("Type the start of a term and press Enter. An empty line stops.");
        try {
            BufferedReader lines = new BufferedReader(new InputStreamReader(in, Charset.defaultCharset()));
            while (true) {
                out.print("> ");
                out.flush();
                String line = lines.readLine();
                if (line == null || line.isEmpty()) {
                    return 0;
                }
                print(fast, line, show, out);
            }
        } catch (IOException e) {
            err.println("Could not read what was typed: " + e.getMessage());
            return 2;
        }
    }

    // One lookup: how many match, then the heaviest, with their weights lined up.
    static void print(Autocomplete autocomplete, String prefix, int show, PrintStream out) {
        int count = autocomplete.count(prefix);
        List<Term> top = autocomplete.top(prefix, show);
        String what = count == 1 ? "1 match" : String.format(Locale.ROOT, "%,d matches", count);
        String shown = top.size() < count ? ", the " + top.size() + " heaviest:" : count == 0 ? "" : ", heaviest first:";
        out.printf(Locale.ROOT, "\"%s\": %s%s%n", prefix, what, shown);
        int width = 0;
        for (Term term : top) {
            width = Math.max(width, String.format(Locale.ROOT, "%,d", term.weight()).length());
        }
        for (Term term : top) {
            out.printf(Locale.ROOT, "  %" + width + "s  %s%n", String.format(Locale.ROOT, "%,d", term.weight()), term.text());
        }
    }

    // Times the same lookups on both versions, and checks they found the same suggestions.
    private static int compare(List<Term> terms, SortedAutocomplete fast, int show, long seed, PrintStream out) {
        List<String> prefixes = prefixes(terms, seed);
        ScanningAutocomplete plain = new ScanningAutocomplete(terms);

        long started = System.nanoTime();
        List<List<Term>> fastAnswers = new ArrayList<>();
        for (String p : prefixes) {
            fastAnswers.add(fast.top(p, show));
        }
        double fastSeconds = (System.nanoTime() - started) / 1e9;

        started = System.nanoTime();
        List<List<Term>> plainAnswers = new ArrayList<>();
        for (String p : prefixes) {
            plainAnswers.add(plain.top(p, show));
        }
        double plainSeconds = (System.nanoTime() - started) / 1e9;

        out.printf(Locale.ROOT, "%n%,d lookups of up to %d suggestions each%n%n", prefixes.size(), show);
        out.printf(Locale.ROOT, "binary searches       %8.3f s%n", fastSeconds);
        out.printf(Locale.ROOT, "checking every term   %8.3f s%n", plainSeconds);
        boolean same = fastAnswers.equals(plainAnswers);
        out.println(same
            ? "Both found the same suggestions for every prefix."
            : "The two versions disagree. That is a bug: please report it.");
        return same ? 0 : 1;
    }

    // Prefixes like a person would type: the first one to three letters of a random term.
    private static List<String> prefixes(List<Term> terms, long seed) {
        SplittableRandom random = new SplittableRandom(seed + 1);
        List<String> prefixes = new ArrayList<>(LOOKUPS);
        for (int i = 0; i < LOOKUPS && !terms.isEmpty(); i++) {
            String key = terms.get(random.nextInt(terms.size())).key();
            prefixes.add(key.substring(0, Math.min(key.length(), 1 + random.nextInt(3))));
        }
        return prefixes;
    }

    private static boolean looksLikeANumber(String arg) {
        return arg.matches("-?\\d+");
    }

    private static String value(String[] args, int i, String option) {
        if (i >= args.length) {
            throw new IllegalArgumentException(option + " needs a value after it.");
        }
        return args[i];
    }

    private static int count(String text, String what) {
        int value = Integer.parseInt(text);
        if (value < 0) {
            throw new IllegalArgumentException(what + " cannot be negative.");
        }
        return value;
    }

    private static String read(String file) {
        try {
            return Files.readString(Path.of(file), StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            throw new IllegalArgumentException("There is no file at " + file + ".");
        } catch (IOException e) {
            throw new IllegalArgumentException("The file " + file + " could not be read: " + e.getMessage());
        }
    }
}

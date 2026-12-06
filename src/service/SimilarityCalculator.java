package service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Measures how much of two texts is the same. No files and no screens here - just text in, number out.
 *
 * How it works: each text is turned into lower-case words (punctuation and spacing are ignored),
 * then cut into overlapping runs of 5 words ("shingles"). The score is the share of the SMALLER
 * text's runs that also appear in the other text. So copying a whole paragraph is caught even if
 * the rest of the document is different, and changing capital letters or spacing does not help.
 */
public final class SimilarityCalculator {
    static final int RUN_LENGTH = 5;

    private SimilarityCalculator() { }

    /** Lower-case words only. "Hello,  World!" -> [hello, world] */
    static List<String> words(String text) {
        List<String> result = new ArrayList<>();
        for (String w : text.toLowerCase().split("[^\\p{L}\\p{N}]+")) {
            if (!w.isEmpty()) result.add(w);
        }
        return result;
    }

    /** Similarity from 0 to 100 (whole percent). Texts with no words score 0. */
    public static int percentSimilar(String a, String b) {
        List<String> wa = words(a), wb = words(b);
        if (wa.isEmpty() || wb.isEmpty()) return 0;

        // very short texts: use shorter runs so they can still be compared
        int run = Math.min(RUN_LENGTH, Math.min(wa.size(), wb.size()));
        Set<String> sa = runs(wa, run), sb = runs(wb, run);

        int shared = 0;
        for (String s : sa) if (sb.contains(s)) shared++;
        return (int) Math.round(100.0 * shared / Math.min(sa.size(), sb.size()));
    }

    private static Set<String> runs(List<String> words, int run) {
        Set<String> result = new HashSet<>();
        for (int i = 0; i + run <= words.size(); i++) {
            result.add(String.join(" ", words.subList(i, i + run)));
        }
        return result;
    }
}

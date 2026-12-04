package lostfound.service;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import lostfound.model.FoundItem;
import lostfound.model.LostReport;

/**
 * Used for WALLET, KEYS, BAG, CLOTHING, OTHER, and whenever either side is OTHER.
 *
 * A match needs BOTH:
 *  - at least one shared keyword in the descriptions (case-insensitive, ignoring short and common words)
 *  - compatible colours: equal ignoring case, or at least one side left blank
 */
public class GeneralMatchStrategy implements MatchStrategy {
    // Common words to ignore when looking for keywords in the description.
    private static final Set<String> IGNORED_WORDS = new HashSet<>(Arrays.asList(
            "the", "and", "with", "for", "has", "have", "was", "were", "this", "that",
            "from", "not", "but", "its", "very", "left", "lost", "found"));

    @Override
    public boolean isMatch(LostReport lostReport, FoundItem foundItem) {
        return colourCompatible(lostReport.getColor(), foundItem.getColor())
                && sharesKeyword(lostReport.getDescription(), foundItem.getDescription());
    }

    // Equal ignoring case, or at least one side blank (unknown colour does not rule a match out).
    static boolean colourCompatible(String a, String b) {
        if (a == null || a.isBlank() || b == null || b.isBlank()) {
            return true;
        }
        return a.trim().equalsIgnoreCase(b.trim());
    }

    private static boolean sharesKeyword(String a, String b) {
        Set<String> wordsA = keywords(a);
        wordsA.retainAll(keywords(b));
        return !wordsA.isEmpty();
    }

    // Returns a set of keywords in the given text, ignoring case, short words, and common words.
    private static Set<String> keywords(String text) {
        Set<String> words = new HashSet<>();
        if (text == null) {
            return words;
        }
        for (String w : text.toLowerCase().split("[^\\p{L}\\p{N}]+")) { // This expression is in regex. it just works. Leave it alone
            if (w.length() >= 3 && !IGNORED_WORDS.contains(w)) {
                words.add(w);
            }
        }
        return words;
    }
}

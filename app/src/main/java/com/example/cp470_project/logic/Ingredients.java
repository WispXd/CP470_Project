package com.example.cp470_project.logic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Helpers for normalising and comparing ingredient names. Pure Java so it can be unit tested. */
public final class Ingredients {

    /** Things almost every kitchen has; they never count as "missing". */
    private static final Set<String> STAPLES = new HashSet<>(Arrays.asList(
            "salt", "pepper", "black pepper", "water", "oil", "olive oil", "vegetable oil"));

    private Ingredients() {
    }

    /**
     * Lower-cases, strips punctuation, collapses whitespace and singularises the last word,
     * so "Tomatoes", "tomato" and " TOMATO! " all become "tomato".
     */
    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N} ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (s.isEmpty()) {
            return s;
        }
        int lastSpace = s.lastIndexOf(' ');
        String head = lastSpace < 0 ? "" : s.substring(0, lastSpace + 1);
        String last = lastSpace < 0 ? s : s.substring(lastSpace + 1);
        return head + singular(last);
    }

    static String singular(String word) {
        if (word.length() > 4 && word.endsWith("ies")) {
            return word.substring(0, word.length() - 3) + "y";      // berries -> berry
        }
        if (word.length() > 4 && word.endsWith("oes")) {
            return word.substring(0, word.length() - 2);            // tomatoes -> tomato
        }
        if (word.length() > 3 && word.endsWith("s") && !word.endsWith("ss") && !word.endsWith("us")) {
            return word.substring(0, word.length() - 1);            // eggs -> egg
        }
        return word;
    }

    /** @param normalized a name already passed through {@link #normalize(String)} */
    public static boolean isStaple(String normalized) {
        return STAPLES.contains(normalized);
    }

    /** True if {@code needle} appears in {@code haystack} as whole words ("cheese" in "feta cheese"). */
    public static boolean containsWord(String haystack, String needle) {
        return (" " + haystack + " ").contains(" " + needle + " ");
    }

    /** "feta cheese" -> "Feta cheese" for display. */
    public static String display(String name) {
        if (name == null || name.isEmpty()) {
            return "";
        }
        return name.substring(0, 1).toUpperCase(Locale.getDefault()) + name.substring(1);
    }

    /** Splits user input on new lines, commas or semicolons and drops blanks. */
    public static List<String> parseList(String text) {
        return split(text, "[\\n,;]");
    }

    /** Splits user input on new lines only (used for steps, which may contain commas). */
    public static List<String> parseLines(String text) {
        return split(text, "\\n");
    }

    private static List<String> split(String text, String regex) {
        List<String> out = new ArrayList<>();
        if (text == null) {
            return out;
        }
        for (String part : text.split(regex)) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                out.add(trimmed);
            }
        }
        return out;
    }
}

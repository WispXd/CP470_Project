package com.example.cp470_project.logic;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Finds ingredient names in text read off packaging ("HALF &amp; HALF CREAM", "Yogourt nature",
 * "lactose free partly skimmed milk"). Pure Java so it can be unit tested.
 *
 * <p>The image labeller only knows general categories, so it can't tell what is inside a carton
 * or tub. Reading the label fills that gap. Canadian packaging is bilingual, so common French
 * words are mapped to English, and a few well-known grocery brands hint at what a package holds.
 * Everything found is a suggestion the user confirms, never added automatically.
 */
public final class LabelTextMatcher {

    /** Confidence given to an ingredient name printed on the package. */
    public static final float WORD_CONFIDENCE = 0.9f;
    /** Confidence given to a guess from a brand name alone. */
    public static final float BRAND_CONFIDENCE = 0.7f;

    /** Everyday groceries worth recognising even if no recipe uses them yet. */
    public static final List<String> COMMON_FOODS = Collections.unmodifiableList(Arrays.asList(
            "milk", "cream", "sour cream", "cream cheese", "whipping cream", "yogurt", "butter",
            "cheese", "cheddar cheese", "mozzarella", "parmesan cheese", "feta cheese", "egg",
            "bread", "tortilla", "rice", "pasta", "noodle", "flour", "sugar", "honey", "oats",
            "chicken", "beef", "ground beef", "pork", "bacon", "ham", "sausage", "turkey",
            "salmon", "tuna", "shrimp", "tofu", "bean", "chickpea", "lentil",
            "apple", "banana", "orange", "lemon", "lime", "strawberry", "blueberry", "grape",
            "avocado", "tomato", "potato", "onion", "garlic", "carrot", "celery", "cucumber",
            "lettuce", "spinach", "broccoli", "cabbage", "mushroom", "bell pepper", "zucchini",
            "corn", "pea", "ginger", "basil", "orange juice", "apple juice", "ketchup",
            "mayonnaise", "mustard", "salsa", "hummus", "jam", "peanut butter", "soy sauce"));

    /**
     * Other words for an ingredient, after accents are removed: French (from bilingual labels),
     * other spellings, and phrases that name the product. Keys are matched as whole words.
     */
    private static final Map<String, String> SYNONYMS = new LinkedHashMap<>();
    /** A brand name hints at the product, at lower confidence. */
    private static final Map<String, String> BRANDS = new LinkedHashMap<>();

    static {
        // Other spellings and product phrases
        SYNONYMS.put("yogourt", "yogurt");
        SYNONYMS.put("yoghurt", "yogurt");
        SYNONYMS.put("half and half", "cream");
        SYNONYMS.put("table cream", "cream");
        SYNONYMS.put("cereal cream", "cream");
        SYNONYMS.put("coffee cream", "cream");
        SYNONYMS.put("whipping", "whipping cream");
        SYNONYMS.put("2 milk", "milk");
        SYNONYMS.put("skim", "milk");
        SYNONYMS.put("skimmed", "milk");
        SYNONYMS.put("chilli", "chili");
        // French
        SYNONYMS.put("lait", "milk");
        SYNONYMS.put("creme", "cream");
        SYNONYMS.put("creme sure", "sour cream");
        SYNONYMS.put("fromage a la creme", "cream cheese");
        SYNONYMS.put("beurre", "butter");
        SYNONYMS.put("beurre d arachide", "peanut butter");
        SYNONYMS.put("fromage", "cheese");
        SYNONYMS.put("oeuf", "egg");
        SYNONYMS.put("poulet", "chicken");
        SYNONYMS.put("boeuf", "beef");
        SYNONYMS.put("porc", "pork");
        SYNONYMS.put("jambon", "ham");
        SYNONYMS.put("saumon", "salmon");
        SYNONYMS.put("thon", "tuna");
        SYNONYMS.put("pomme", "apple");
        SYNONYMS.put("pomme de terre", "potato");
        SYNONYMS.put("tomate", "tomato");
        SYNONYMS.put("oignon", "onion");
        SYNONYMS.put("ail", "garlic");
        SYNONYMS.put("carotte", "carrot");
        SYNONYMS.put("laitue", "lettuce");
        SYNONYMS.put("epinard", "spinach");
        SYNONYMS.put("champignon", "mushroom");
        SYNONYMS.put("jus d orange", "orange juice");
        SYNONYMS.put("jus de pomme", "apple juice");
        SYNONYMS.put("miel", "honey");
        SYNONYMS.put("farine", "flour");
        SYNONYMS.put("sucre", "sugar");
        SYNONYMS.put("moutarde", "mustard");

        // Brands whose packages are almost always one thing (seen in Canadian fridges)
        BRANDS.put("natrel", "milk");
        BRANDS.put("lactantia", "milk");
        BRANDS.put("neilson", "milk");
        BRANDS.put("beatrice", "milk");
        BRANDS.put("liberte", "yogurt");
        BRANDS.put("oikos", "yogurt");
        BRANDS.put("activia", "yogurt");
        BRANDS.put("astro", "yogurt");
        BRANDS.put("iogo", "yogurt");
        BRANDS.put("black diamond", "cheese");
        BRANDS.put("tropicana", "orange juice");
        BRANDS.put("heinz", "ketchup");
        BRANDS.put("hellmann", "mayonnaise");
        BRANDS.put("kraft dinner", "pasta");
    }

    /** One ingredient found in the text. */
    public static final class Match {
        private final String name;
        private final float confidence;

        Match(String name, float confidence) {
            this.name = name;
            this.confidence = confidence;
        }

        public String getName() { return name; }
        public float getConfidence() { return confidence; }

        @Override
        public String toString() {
            return name + " (" + confidence + ")";
        }
    }

    private LabelTextMatcher() {
    }

    /**
     * Ingredients named in {@code text}, each once, most confident first.
     *
     * @param vocabulary ingredient names to look for (normalised or not), e.g. every recipe
     *                   ingredient plus {@link #COMMON_FOODS}
     */
    public static List<Match> find(String text, Collection<String> vocabulary) {
        List<String> tokens = tokens(text);
        List<Match> out = new ArrayList<>();
        if (tokens.isEmpty()) {
            return out;
        }

        // Phrases to look for: the vocabulary itself, then synonyms and brands.
        Map<String, String> words = new LinkedHashMap<>();
        for (String name : vocabulary) {
            String n = Ingredients.normalize(name);
            if (!n.isEmpty() && !Ingredients.isStaple(n)) {
                words.put(phrase(n), n);
            }
        }
        for (Map.Entry<String, String> e : SYNONYMS.entrySet()) {
            words.put(phrase(e.getKey()), e.getValue());
        }

        Map<String, Float> found = new LinkedHashMap<>();
        // Longest phrases first: "sour cream" claims its words before "cream" can.
        matchLongestFirst(tokens, words, WORD_CONFIDENCE, found);
        Map<String, String> brands = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : BRANDS.entrySet()) {
            brands.put(phrase(e.getKey()), e.getValue());
        }
        matchLongestFirst(tokens, brands, BRAND_CONFIDENCE, found);

        for (Map.Entry<String, Float> e : found.entrySet()) {
            out.add(new Match(e.getKey(), e.getValue()));
        }
        Collections.sort(out, (a, b) -> Float.compare(b.confidence, a.confidence));
        return out;
    }

    private static void matchLongestFirst(List<String> tokens, Map<String, String> phrases,
                                          float confidence, Map<String, Float> found) {
        List<String> keys = new ArrayList<>(phrases.keySet());
        Collections.sort(keys, (a, b) -> Integer.compare(wordCount(b), wordCount(a)));
        for (String key : keys) {
            String[] parts = key.split(" ");
            for (int i = 0; i + parts.length <= tokens.size(); i++) {
                if (matchesAt(tokens, i, parts)) {
                    String ingredient = Ingredients.normalize(phrases.get(key));
                    Float before = found.get(ingredient);
                    if (before == null || before < confidence) {
                        found.put(ingredient, confidence);
                    }
                    for (int j = 0; j < parts.length; j++) {
                        tokens.set(i + j, ""); // used up: shorter phrases can't match inside it
                    }
                }
            }
        }
    }

    private static boolean matchesAt(List<String> tokens, int start, String[] parts) {
        for (int j = 0; j < parts.length; j++) {
            if (!tokens.get(start + j).equals(parts[j])) {
                return false;
            }
        }
        return true;
    }

    private static int wordCount(String phrase) {
        return phrase.split(" ").length;
    }

    /** Lower case, accents removed, "&amp;" as "and", punctuation as spaces, every word singular. */
    static List<String> tokens(String text) {
        List<String> out = new ArrayList<>();
        if (text == null) {
            return out;
        }
        String s = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace("œ", "oe").replace("Œ", "oe")
                .toLowerCase(Locale.ROOT)
                .replace("&", " and ")
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
        if (s.isEmpty()) {
            return out;
        }
        for (String word : s.split(" ")) {
            out.add(Ingredients.singular(word));
        }
        return out;
    }

    /** A phrase in the same form as {@link #tokens}, so it can be compared word by word. */
    private static String phrase(String raw) {
        StringBuilder sb = new StringBuilder();
        for (String word : tokens(raw)) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(word);
        }
        return sb.toString(); // not String.join: that needs Android 8 (API 26)
    }

    /** All the names worth looking for: recipe ingredients plus common groceries, no staples. */
    public static Set<String> vocabulary(Collection<String> recipeIngredients) {
        Set<String> all = new LinkedHashSet<>();
        for (String name : recipeIngredients) {
            all.add(Ingredients.normalize(name));
        }
        for (String name : COMMON_FOODS) {
            all.add(Ingredients.normalize(name));
        }
        return all;
    }
}

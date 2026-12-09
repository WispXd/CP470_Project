package com.example.cp470_project.logic;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Reading ingredients off package labels (the text recognizer's output). */
public class LabelTextMatcherTest {

    private static final List<String> RECIPE_INGREDIENTS =
            Arrays.asList("eggs", "milk", "butter", "salt", "tomatoes", "feta cheese", "coconut milk", "oats");

    private static List<String> names(String text) {
        List<String> names = new ArrayList<>();
        for (LabelTextMatcher.Match m : LabelTextMatcher.find(text,
                LabelTextMatcher.vocabulary(RECIPE_INGREDIENTS))) {
            names.add(m.getName());
        }
        return names;
    }

    /** Roughly what the text recognizer reads from a fridge with milk, yogurt and cream cartons. */
    private static final String DAIRY_FRIDGE =
            "Natrel\nFINE-FILTERED · FINEMENT FILTRÉ\nSans Lactose Free\n2%\n"
                    + "Dairy product made with lactose free partly skimmed milk\n"
                    + "Yogourt 2% M.G. LIBERTÉ classique NATURE PLAIN 1kg\n"
                    + "Sealtest HALF & HALF CREAM 10%\n"
                    + "Nutrition Facts Valeur nutritive Calories 110\n"
                    + "Ingredients: Ultrafiltered partly skimmed milk with vitamin A palmitate and vitamin D3 added, Water, Lactase.";

    @Test
    public void dairyFridgeFindsMilkYogurtAndCream() {
        List<String> found = names(DAIRY_FRIDGE);
        assertTrue(found.toString(), found.contains("milk"));
        assertTrue(found.toString(), found.contains("yogurt"));
        assertTrue(found.toString(), found.contains("cream"));
    }

    @Test
    public void staplesAndNutritionWordsAreIgnored() {
        List<String> found = names(DAIRY_FRIDGE);
        assertFalse(found.contains("water"));
        assertFalse(found.contains("vitamin"));
        assertEquals("each ingredient once: " + found, found.size(), new java.util.HashSet<>(found).size());
    }

    @Test
    public void frenchWordsAndAccentsMapToEnglish() {
        assertTrue(names("ŒUFS FRAIS").contains("egg"));
        assertTrue(names("Beurre salé").contains("butter"));
        assertTrue(names("Crème sure").contains("sour cream"));
        assertTrue(names("Lait 2 %").contains("milk"));
        assertTrue(names("Fromage à la crème").contains("cream cheese"));
    }

    @Test
    public void longerNamesWinOverTheWordsInsideThem() {
        List<String> found = names("Sour cream");
        assertTrue(found.contains("sour cream"));
        assertFalse(found.toString(), found.contains("cream"));

        List<String> coconut = names("Thai coconut milk 400 mL");
        assertTrue(coconut.contains("coconut milk"));
        assertFalse(coconut.toString(), coconut.contains("milk"));
    }

    @Test
    public void pluralsAndWholeWordsOnly() {
        assertTrue(names("Large brown EGGS, 12").contains("egg"));
        assertTrue(names("Cherry tomatoes").contains("tomato"));
        // "buttermilk" is neither butter nor milk on its own; "laitier" is not "lait".
        List<String> found = names("Buttermilk produit laitier");
        assertFalse(found.toString(), found.contains("butter"));
        assertFalse(found.toString(), found.contains("milk"));
    }

    @Test
    public void brandOnlyGuessesAtLowerConfidence() {
        List<LabelTextMatcher.Match> matches = LabelTextMatcher.find("LIBERTÉ classique",
                LabelTextMatcher.vocabulary(RECIPE_INGREDIENTS));
        assertEquals(1, matches.size());
        assertEquals("yogurt", matches.get(0).getName());
        assertEquals(LabelTextMatcher.BRAND_CONFIDENCE, matches.get(0).getConfidence(), 0.001);
    }

    @Test
    public void wordBeatsBrandForTheSameIngredient() {
        List<LabelTextMatcher.Match> matches = LabelTextMatcher.find("Natrel milk",
                LabelTextMatcher.vocabulary(RECIPE_INGREDIENTS));
        assertEquals(1, matches.size());
        assertEquals(LabelTextMatcher.WORD_CONFIDENCE, matches.get(0).getConfidence(), 0.001);
    }

    @Test
    public void emptyOrNoFoodTextGivesNothing() {
        assertTrue(names("").isEmpty());
        assertTrue(names(null).isEmpty());
        assertTrue(names("MAX MED Nutrition Facts 250 mL").isEmpty());
    }
}

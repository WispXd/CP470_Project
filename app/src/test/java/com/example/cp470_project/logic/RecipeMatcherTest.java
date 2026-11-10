package com.example.cp470_project.logic;

import com.example.cp470_project.model.Difficulty;
import com.example.cp470_project.model.Recipe;
import com.example.cp470_project.model.RecipeMatch;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RecipeMatcherTest {

    private static Recipe recipe(String name, int minutes, String... ingredients) {
        return new Recipe.Builder(name).cookTime(minutes).ingredients(ingredients).steps("Cook.").build();
    }

    @Test
    public void normalize_handlesCaseWhitespaceAndPlurals() {
        assertEquals("tomato", Ingredients.normalize("  Tomatoes "));
        assertEquals("egg", Ingredients.normalize("EGGS"));
        assertEquals("berry", Ingredients.normalize("berries"));
        assertEquals("red onion", Ingredients.normalize("Red   Onions!"));
        assertEquals("glass", Ingredients.normalize("glass"));
    }

    @Test
    public void staplesAreAlwaysAvailable() {
        RecipeMatcher matcher = new RecipeMatcher(Collections.<String>emptyList());
        assertTrue(matcher.hasIngredient("salt"));
        assertTrue(matcher.hasIngredient("Olive oil"));
        assertFalse(matcher.hasIngredient("egg"));
    }

    @Test
    public void wordContainmentMatchesBothWays() {
        RecipeMatcher matcher = new RecipeMatcher(Arrays.asList("cheddar cheese", "tomatoes"));
        assertTrue(matcher.hasIngredient("cheese"));     // pantry more specific
        assertTrue(matcher.hasIngredient("tomato"));
        RecipeMatcher generic = new RecipeMatcher(Collections.singletonList("cheese"));
        assertTrue(generic.hasIngredient("feta cheese")); // generic camera label
        assertFalse(generic.hasIngredient("cheesecake")); // not a whole-word match
    }

    @Test
    public void match_splitsHaveAndMissing() {
        RecipeMatch m = new RecipeMatcher(Arrays.asList("eggs", "milk"))
                .match(recipe("Eggs", 10, "egg", "milk", "butter", "salt"));
        assertEquals(Arrays.asList("egg", "milk", "salt"), m.getHave());
        assertEquals(Collections.singletonList("butter"), m.getMissing());
        assertEquals(0.75, m.getScore(), 1e-9);
        assertFalse(m.canMakeNow());
    }

    @Test
    public void rank_ordersBestMatchFirstAndAppliesFilters() {
        List<Recipe> recipes = Arrays.asList(
                recipe("Toast", 5, "bread", "butter"),
                recipe("Omelette", 10, "egg", "cheese"),
                recipe("Roast", 120, "egg", "beef"));
        RecipeMatcher matcher = new RecipeMatcher(Arrays.asList("egg", "cheese"));

        List<RecipeMatch> all = matcher.rank(recipes, null);
        assertEquals("Omelette", all.get(0).getRecipe().getName());
        assertEquals("Roast", all.get(1).getRecipe().getName());
        assertEquals("Toast", all.get(2).getRecipe().getName());

        List<RecipeMatch> quick = matcher.rank(recipes, new RecipeFilter().setMaxMinutes(30));
        assertEquals(2, quick.size());

        List<RecipeMatch> ready = matcher.rank(recipes, new RecipeFilter().setReadyToCookOnly(true));
        assertEquals(1, ready.size());
        assertEquals("Omelette", ready.get(0).getRecipe().getName());
    }

    @Test
    public void filter_dietDifficultyAndCuisine() {
        Recipe salad = new Recipe.Builder("Salad").cuisine("Greek").difficulty(Difficulty.EASY)
                .diet(true, true, true).ingredients("lettuce").steps("Toss.").build();
        Recipe carbonara = new Recipe.Builder("Carbonara").cuisine("Italian").difficulty(Difficulty.HARD)
                .diet(false, false, false).ingredients("pasta").steps("Cook.").build();

        assertTrue(new RecipeFilter().setVegetarian(true).accepts(salad));
        assertFalse(new RecipeFilter().setVegetarian(true).accepts(carbonara));
        assertFalse(new RecipeFilter().setHalal(true).accepts(carbonara));
        assertTrue(new RecipeFilter().setDifficulty(Difficulty.HARD).accepts(carbonara));
        assertTrue(new RecipeFilter().setCuisine("italian").accepts(carbonara));
        assertFalse(new RecipeFilter().setFavouritesOnly(true).accepts(salad));
    }

    @Test
    public void parseList_splitsOnCommasAndNewLines() {
        assertEquals(Arrays.asList("eggs", "milk", "bread"), Ingredients.parseList(" eggs, milk\n\nbread ;"));
        assertEquals(Arrays.asList("Boil water, then add pasta.", "Drain."),
                Ingredients.parseLines("Boil water, then add pasta.\nDrain.\n"));
    }
}

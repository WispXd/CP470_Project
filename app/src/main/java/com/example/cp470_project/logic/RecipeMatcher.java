package com.example.cp470_project.logic;

import com.example.cp470_project.model.Recipe;
import com.example.cp470_project.model.RecipeMatch;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Compares recipes against the user's pantry and ranks them by how many ingredients the user
 * already has. Pure Java so it can be unit tested without a device.
 */
public class RecipeMatcher {

    private final Set<String> pantry = new HashSet<>();

    public RecipeMatcher(Collection<String> pantryItems) {
        for (String item : pantryItems) {
            String n = Ingredients.normalize(item);
            if (!n.isEmpty()) {
                pantry.add(n);
            }
        }
    }

    /**
     * An ingredient counts as available if it is a staple, an exact match, or one name contains
     * the other as whole words, e.g. pantry "cheddar cheese" satisfies recipe "cheese", and the
     * generic camera label "cheese" satisfies recipe "feta cheese".
     */
    public boolean hasIngredient(String ingredient) {
        String n = Ingredients.normalize(ingredient);
        if (n.isEmpty()) {
            return false;
        }
        if (Ingredients.isStaple(n) || pantry.contains(n)) {
            return true;
        }
        for (String p : pantry) {
            if (Ingredients.containsWord(p, n) || Ingredients.containsWord(n, p)) {
                return true;
            }
        }
        return false;
    }

    public RecipeMatch match(Recipe recipe) {
        List<String> have = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (String ingredient : recipe.getIngredients()) {
            if (hasIngredient(ingredient)) {
                have.add(ingredient);
            } else {
                missing.add(ingredient);
            }
        }
        return new RecipeMatch(recipe, have, missing);
    }

    /** Filters (filter may be null) and sorts: best match first, then fewest missing, then name. */
    public List<RecipeMatch> rank(List<Recipe> recipes, RecipeFilter filter) {
        List<RecipeMatch> out = new ArrayList<>();
        for (Recipe r : recipes) {
            if (filter != null && !filter.accepts(r)) {
                continue;
            }
            RecipeMatch m = match(r);
            if (filter != null && filter.isReadyToCookOnly() && !m.canMakeNow()) {
                continue;
            }
            out.add(m);
        }
        // Collections.sort rather than List.sort: List.sort needs API 24 and minSdk is 23.
        Collections.sort(out, (a, b) -> {
            int c = Double.compare(b.getScore(), a.getScore());
            if (c != 0) return c;
            c = Integer.compare(a.getMissing().size(), b.getMissing().size());
            if (c != 0) return c;
            return a.getRecipe().getName().compareToIgnoreCase(b.getRecipe().getName());
        });
        return out;
    }
}

package com.example.cp470_project.model;

import java.util.Collections;
import java.util.List;

/** Result of comparing a recipe against the user's pantry. */
public class RecipeMatch {
    private final Recipe recipe;
    private final List<String> have;
    private final List<String> missing;

    public RecipeMatch(Recipe recipe, List<String> have, List<String> missing) {
        this.recipe = recipe;
        this.have = Collections.unmodifiableList(have);
        this.missing = Collections.unmodifiableList(missing);
    }

    public Recipe getRecipe() { return recipe; }

    /** Recipe ingredients (original spelling) the user already has. */
    public List<String> getHave() { return have; }

    /** Recipe ingredients (original spelling) the user still needs. */
    public List<String> getMissing() { return missing; }

    /** Fraction of ingredients the user has, from 0.0 to 1.0. */
    public double getScore() {
        int total = have.size() + missing.size();
        return total == 0 ? 0 : (double) have.size() / total;
    }

    public boolean canMakeNow() {
        return missing.isEmpty();
    }
}

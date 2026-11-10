package com.example.cp470_project.logic;

import com.example.cp470_project.model.Difficulty;
import com.example.cp470_project.model.Recipe;

/** User-selected filters for the recipe list. Unset values mean "any". */
public class RecipeFilter {
    private int maxMinutes;          // 0 = any
    private Difficulty difficulty;   // null = any
    private String cuisine;          // null = any
    private boolean vegetarian;
    private boolean glutenFree;
    private boolean halal;
    private boolean favouritesOnly;
    private boolean readyToCookOnly;

    public RecipeFilter setMaxMinutes(int maxMinutes) { this.maxMinutes = maxMinutes; return this; }
    public RecipeFilter setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; return this; }
    public RecipeFilter setCuisine(String cuisine) { this.cuisine = cuisine; return this; }
    public RecipeFilter setVegetarian(boolean vegetarian) { this.vegetarian = vegetarian; return this; }
    public RecipeFilter setGlutenFree(boolean glutenFree) { this.glutenFree = glutenFree; return this; }
    public RecipeFilter setHalal(boolean halal) { this.halal = halal; return this; }
    public RecipeFilter setFavouritesOnly(boolean favouritesOnly) { this.favouritesOnly = favouritesOnly; return this; }
    public RecipeFilter setReadyToCookOnly(boolean readyToCookOnly) { this.readyToCookOnly = readyToCookOnly; return this; }

    /** Applied after matching, because it depends on the pantry rather than the recipe alone. */
    public boolean isReadyToCookOnly() { return readyToCookOnly; }

    /** Checks every recipe-level filter (everything except "ready to cook"). */
    public boolean accepts(Recipe r) {
        if (maxMinutes > 0 && r.getCookTimeMinutes() > maxMinutes) return false;
        if (difficulty != null && r.getDifficulty() != difficulty) return false;
        if (cuisine != null && !cuisine.equalsIgnoreCase(r.getCuisine())) return false;
        if (vegetarian && !r.isVegetarian()) return false;
        if (glutenFree && !r.isGlutenFree()) return false;
        if (halal && !r.isHalal()) return false;
        if (favouritesOnly && !r.isFavourite()) return false;
        return true;
    }
}

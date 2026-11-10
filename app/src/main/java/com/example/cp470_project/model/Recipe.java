package com.example.cp470_project.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** A recipe with its ingredient list, ordered steps and dietary tags. Build with {@link Builder}. */
public class Recipe {
    private long id;
    private final String name;
    private final String cuisine;
    private final Difficulty difficulty;
    private final int cookTimeMinutes;
    private final boolean vegetarian;
    private final boolean glutenFree;
    private final boolean halal;
    private final List<String> ingredients;
    private final List<String> steps;
    private final boolean userCreated;
    private boolean favourite;

    private Recipe(Builder b) {
        this.id = b.id;
        this.name = b.name;
        this.cuisine = b.cuisine;
        this.difficulty = b.difficulty;
        this.cookTimeMinutes = b.cookTimeMinutes;
        this.vegetarian = b.vegetarian;
        this.glutenFree = b.glutenFree;
        this.halal = b.halal;
        this.ingredients = Collections.unmodifiableList(new ArrayList<>(b.ingredients));
        this.steps = Collections.unmodifiableList(new ArrayList<>(b.steps));
        this.userCreated = b.userCreated;
        this.favourite = b.favourite;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getName() { return name; }
    public String getCuisine() { return cuisine; }
    public Difficulty getDifficulty() { return difficulty; }
    public int getCookTimeMinutes() { return cookTimeMinutes; }
    public boolean isVegetarian() { return vegetarian; }
    public boolean isGlutenFree() { return glutenFree; }
    public boolean isHalal() { return halal; }
    public List<String> getIngredients() { return ingredients; }
    public List<String> getSteps() { return steps; }
    public boolean isUserCreated() { return userCreated; }
    public boolean isFavourite() { return favourite; }
    public void setFavourite(boolean favourite) { this.favourite = favourite; }

    public static class Builder {
        private long id;
        private final String name;
        private String cuisine = "Other";
        private Difficulty difficulty = Difficulty.EASY;
        private int cookTimeMinutes;
        private boolean vegetarian;
        private boolean glutenFree;
        private boolean halal;
        private final List<String> ingredients = new ArrayList<>();
        private final List<String> steps = new ArrayList<>();
        private boolean userCreated;
        private boolean favourite;

        public Builder(String name) { this.name = name; }

        public Builder id(long id) { this.id = id; return this; }
        public Builder cuisine(String cuisine) { this.cuisine = cuisine; return this; }
        public Builder difficulty(Difficulty difficulty) { this.difficulty = difficulty; return this; }
        public Builder cookTime(int minutes) { this.cookTimeMinutes = minutes; return this; }
        public Builder vegetarian(boolean value) { this.vegetarian = value; return this; }
        public Builder glutenFree(boolean value) { this.glutenFree = value; return this; }
        public Builder halal(boolean value) { this.halal = value; return this; }

        /** Convenience for setting all three dietary tags at once. */
        public Builder diet(boolean vegetarian, boolean glutenFree, boolean halal) {
            this.vegetarian = vegetarian;
            this.glutenFree = glutenFree;
            this.halal = halal;
            return this;
        }

        public Builder ingredients(String... items) { return ingredients(Arrays.asList(items)); }
        public Builder ingredients(List<String> items) { ingredients.addAll(items); return this; }
        public Builder steps(String... items) { return steps(Arrays.asList(items)); }
        public Builder steps(List<String> items) { steps.addAll(items); return this; }
        public Builder userCreated(boolean value) { this.userCreated = value; return this; }
        public Builder favourite(boolean value) { this.favourite = value; return this; }

        public Recipe build() { return new Recipe(this); }
    }
}

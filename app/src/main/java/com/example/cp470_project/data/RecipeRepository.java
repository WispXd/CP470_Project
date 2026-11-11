package com.example.cp470_project.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.Nullable;

import com.example.cp470_project.model.Difficulty;
import com.example.cp470_project.model.Recipe;
import com.example.cp470_project.model.Review;

import java.util.ArrayList;
import java.util.List;

import static com.example.cp470_project.data.DatabaseHelper.C_COMMENT;
import static com.example.cp470_project.data.DatabaseHelper.C_COOK_TIME;
import static com.example.cp470_project.data.DatabaseHelper.C_CREATED_AT;
import static com.example.cp470_project.data.DatabaseHelper.C_CUISINE;
import static com.example.cp470_project.data.DatabaseHelper.C_DIFFICULTY;
import static com.example.cp470_project.data.DatabaseHelper.C_FAVOURITE;
import static com.example.cp470_project.data.DatabaseHelper.C_GLUTEN_FREE;
import static com.example.cp470_project.data.DatabaseHelper.C_HALAL;
import static com.example.cp470_project.data.DatabaseHelper.C_ID;
import static com.example.cp470_project.data.DatabaseHelper.C_NAME;
import static com.example.cp470_project.data.DatabaseHelper.C_POSITION;
import static com.example.cp470_project.data.DatabaseHelper.C_RATING;
import static com.example.cp470_project.data.DatabaseHelper.C_RECIPE_ID;
import static com.example.cp470_project.data.DatabaseHelper.C_TEXT;
import static com.example.cp470_project.data.DatabaseHelper.C_USER_CREATED;
import static com.example.cp470_project.data.DatabaseHelper.C_VEGETARIAN;
import static com.example.cp470_project.data.DatabaseHelper.T_INGREDIENTS;
import static com.example.cp470_project.data.DatabaseHelper.T_RECIPES;
import static com.example.cp470_project.data.DatabaseHelper.T_REVIEWS;
import static com.example.cp470_project.data.DatabaseHelper.T_STEPS;

/** Recipes, favourites and reviews. */
public class RecipeRepository {

    private final DatabaseHelper helper;

    public RecipeRepository(Context context) {
        this(DatabaseHelper.getInstance(context));
    }

    /** Lets tests pass in an in-memory database. */
    RecipeRepository(DatabaseHelper helper) {
        this.helper = helper;
    }

    public List<Recipe> getAll() {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<Recipe> recipes = new ArrayList<>();
        try (Cursor c = db.query(T_RECIPES, null, null, null, null, null, C_NAME + " COLLATE NOCASE")) {
            while (c.moveToNext()) {
                recipes.add(read(db, c));
            }
        }
        return recipes;
    }

    @Nullable
    public Recipe getById(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(T_RECIPES, null, C_ID + " = ?", new String[]{String.valueOf(id)},
                null, null, null)) {
            return c.moveToFirst() ? read(db, c) : null;
        }
    }

    public long insert(Recipe recipe) {
        return DatabaseHelper.insertRecipe(helper.getWritableDatabase(), recipe);
    }

    public void setFavourite(long recipeId, boolean favourite) {
        ContentValues v = new ContentValues();
        v.put(C_FAVOURITE, favourite ? 1 : 0);
        helper.getWritableDatabase().update(T_RECIPES, v, C_ID + " = ?", new String[]{String.valueOf(recipeId)});
    }

    /** Ingredients, steps and reviews are removed by ON DELETE CASCADE. */
    public void delete(long recipeId) {
        helper.getWritableDatabase().delete(T_RECIPES, C_ID + " = ?", new String[]{String.valueOf(recipeId)});
    }

    public List<String> getCuisines() {
        List<String> cuisines = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query(true, T_RECIPES, new String[]{C_CUISINE},
                null, null, null, null, C_CUISINE + " COLLATE NOCASE", null)) {
            while (c.moveToNext()) {
                cuisines.add(c.getString(0));
            }
        }
        return cuisines;
    }

    /** Every distinct ingredient used by any recipe; helps rank camera labels. */
    public List<String> getAllIngredientNames() {
        List<String> names = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query(true, T_INGREDIENTS, new String[]{C_NAME},
                null, null, null, null, null, null)) {
            while (c.moveToNext()) {
                names.add(c.getString(0));
            }
        }
        return names;
    }

    public List<Review> getReviews(long recipeId) {
        List<Review> reviews = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query(T_REVIEWS, null, C_RECIPE_ID + " = ?",
                new String[]{String.valueOf(recipeId)}, null, null, C_CREATED_AT + " DESC")) {
            while (c.moveToNext()) {
                reviews.add(new Review(
                        c.getLong(c.getColumnIndexOrThrow(C_ID)),
                        c.getLong(c.getColumnIndexOrThrow(C_RECIPE_ID)),
                        c.getInt(c.getColumnIndexOrThrow(C_RATING)),
                        c.getString(c.getColumnIndexOrThrow(C_COMMENT)),
                        c.getLong(c.getColumnIndexOrThrow(C_CREATED_AT))));
            }
        }
        return reviews;
    }

    public void addReview(Review review) {
        ContentValues v = new ContentValues();
        v.put(C_RECIPE_ID, review.getRecipeId());
        v.put(C_RATING, review.getRating());
        v.put(C_COMMENT, review.getComment());
        v.put(C_CREATED_AT, review.getCreatedAt());
        helper.getWritableDatabase().insert(T_REVIEWS, null, v);
    }

    private Recipe read(SQLiteDatabase db, Cursor c) {
        long id = c.getLong(c.getColumnIndexOrThrow(C_ID));
        return new Recipe.Builder(c.getString(c.getColumnIndexOrThrow(C_NAME)))
                .id(id)
                .cuisine(c.getString(c.getColumnIndexOrThrow(C_CUISINE)))
                .difficulty(Difficulty.fromString(c.getString(c.getColumnIndexOrThrow(C_DIFFICULTY))))
                .cookTime(c.getInt(c.getColumnIndexOrThrow(C_COOK_TIME)))
                .vegetarian(c.getInt(c.getColumnIndexOrThrow(C_VEGETARIAN)) == 1)
                .glutenFree(c.getInt(c.getColumnIndexOrThrow(C_GLUTEN_FREE)) == 1)
                .halal(c.getInt(c.getColumnIndexOrThrow(C_HALAL)) == 1)
                .favourite(c.getInt(c.getColumnIndexOrThrow(C_FAVOURITE)) == 1)
                .userCreated(c.getInt(c.getColumnIndexOrThrow(C_USER_CREATED)) == 1)
                .ingredients(queryOrdered(db, T_INGREDIENTS, C_NAME, id))
                .steps(queryOrdered(db, T_STEPS, C_TEXT, id))
                .build();
    }

    private List<String> queryOrdered(SQLiteDatabase db, String table, String column, long recipeId) {
        List<String> out = new ArrayList<>();
        try (Cursor c = db.query(table, new String[]{column}, C_RECIPE_ID + " = ?",
                new String[]{String.valueOf(recipeId)}, null, null, C_POSITION)) {
            while (c.moveToNext()) {
                out.add(c.getString(0));
            }
        }
        return out;
    }
}

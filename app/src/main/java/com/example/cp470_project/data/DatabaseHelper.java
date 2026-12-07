package com.example.cp470_project.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.example.cp470_project.model.Recipe;

/**
 * SQLite schema for the app. A single instance is shared app-wide (see {@link #getInstance}).
 *
 * pantry(_id, name UNIQUE, added_at)
 * recipes(_id, name, cuisine, difficulty, cook_time, vegetarian, gluten_free, halal, favourite, user_created)
 * recipe_ingredients(_id, recipe_id -> recipes, position, name)
 * recipe_steps(_id, recipe_id -> recipes, position, text)
 * reviews(_id, recipe_id -> recipes, rating, comment, created_at)
 * scans(_id, created_at, detected, added)   (version 2: scan history; lists are one name per line)
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "fridgechef.db";
    private static final int DB_VERSION = 2;

    public static final String T_PANTRY = "pantry";
    public static final String T_RECIPES = "recipes";
    public static final String T_INGREDIENTS = "recipe_ingredients";
    public static final String T_STEPS = "recipe_steps";
    public static final String T_REVIEWS = "reviews";
    public static final String T_SCANS = "scans";

    public static final String C_ID = "_id";
    public static final String C_NAME = "name";
    public static final String C_ADDED_AT = "added_at";
    public static final String C_CUISINE = "cuisine";
    public static final String C_DIFFICULTY = "difficulty";
    public static final String C_COOK_TIME = "cook_time";
    public static final String C_VEGETARIAN = "vegetarian";
    public static final String C_GLUTEN_FREE = "gluten_free";
    public static final String C_HALAL = "halal";
    public static final String C_FAVOURITE = "favourite";
    public static final String C_USER_CREATED = "user_created";
    public static final String C_RECIPE_ID = "recipe_id";
    public static final String C_POSITION = "position";
    public static final String C_TEXT = "text";
    public static final String C_RATING = "rating";
    public static final String C_COMMENT = "comment";
    public static final String C_CREATED_AT = "created_at";
    public static final String C_DETECTED = "detected";
    public static final String C_ADDED = "added";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    /**
     * Tests only: replaces the shared instance with a fresh, seeded in-memory database so UI tests
     * never touch the real data on the device. Every call starts from a clean database.
     */
    @VisibleForTesting
    public static synchronized void useInMemoryDatabaseForTesting(Context context) {
        // The old instance is not closed: an activity from the previous test may still be finishing.
        instance = createInMemory(context);
    }

    /** Tests only: a private in-memory database (name == null), discarded when closed. */
    @VisibleForTesting
    static DatabaseHelper createInMemory(Context context) {
        return new DatabaseHelper(context.getApplicationContext(), null);
    }

    private DatabaseHelper(Context context) {
        this(context, DB_NAME);
    }

    private DatabaseHelper(Context context, @Nullable String name) {
        super(context, name, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true); // needed for ON DELETE CASCADE
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_PANTRY + " ("
                + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + C_NAME + " TEXT NOT NULL UNIQUE, "
                + C_ADDED_AT + " INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_RECIPES + " ("
                + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + C_NAME + " TEXT NOT NULL, "
                + C_CUISINE + " TEXT NOT NULL, "
                + C_DIFFICULTY + " TEXT NOT NULL, "
                + C_COOK_TIME + " INTEGER NOT NULL, "
                + C_VEGETARIAN + " INTEGER NOT NULL DEFAULT 0, "
                + C_GLUTEN_FREE + " INTEGER NOT NULL DEFAULT 0, "
                + C_HALAL + " INTEGER NOT NULL DEFAULT 0, "
                + C_FAVOURITE + " INTEGER NOT NULL DEFAULT 0, "
                + C_USER_CREATED + " INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE TABLE " + T_INGREDIENTS + " ("
                + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + C_RECIPE_ID + " INTEGER NOT NULL REFERENCES " + T_RECIPES + "(" + C_ID + ") ON DELETE CASCADE, "
                + C_POSITION + " INTEGER NOT NULL, "
                + C_NAME + " TEXT NOT NULL)");

        db.execSQL("CREATE TABLE " + T_STEPS + " ("
                + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + C_RECIPE_ID + " INTEGER NOT NULL REFERENCES " + T_RECIPES + "(" + C_ID + ") ON DELETE CASCADE, "
                + C_POSITION + " INTEGER NOT NULL, "
                + C_TEXT + " TEXT NOT NULL)");

        db.execSQL("CREATE TABLE " + T_REVIEWS + " ("
                + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + C_RECIPE_ID + " INTEGER NOT NULL REFERENCES " + T_RECIPES + "(" + C_ID + ") ON DELETE CASCADE, "
                + C_RATING + " INTEGER NOT NULL, "
                + C_COMMENT + " TEXT, "
                + C_CREATED_AT + " INTEGER NOT NULL)");

        createScansTable(db);

        for (Recipe recipe : SeedData.recipes()) {
            insertRecipe(db, recipe);
        }
    }

    /** Scan history, added in database version 2. */
    private static void createScansTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_SCANS + " ("
                + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + C_CREATED_AT + " INTEGER NOT NULL, "
                + C_DETECTED + " TEXT NOT NULL DEFAULT '', "
                + C_ADDED + " TEXT NOT NULL DEFAULT '')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion == 1) {
            // Version 2 only adds scan history, so keep the user's pantry, recipes and reviews.
            createScansTable(db);
            return;
        }
        // Unknown older version: rebuild from scratch.
        db.execSQL("DROP TABLE IF EXISTS " + T_SCANS);
        db.execSQL("DROP TABLE IF EXISTS " + T_REVIEWS);
        db.execSQL("DROP TABLE IF EXISTS " + T_STEPS);
        db.execSQL("DROP TABLE IF EXISTS " + T_INGREDIENTS);
        db.execSQL("DROP TABLE IF EXISTS " + T_RECIPES);
        db.execSQL("DROP TABLE IF EXISTS " + T_PANTRY);
        onCreate(db);
    }

    /** Inserts a recipe with its ingredients and steps in one transaction. */
    static long insertRecipe(SQLiteDatabase db, Recipe r) {
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put(C_NAME, r.getName());
            v.put(C_CUISINE, r.getCuisine());
            v.put(C_DIFFICULTY, r.getDifficulty().name());
            v.put(C_COOK_TIME, r.getCookTimeMinutes());
            v.put(C_VEGETARIAN, r.isVegetarian() ? 1 : 0);
            v.put(C_GLUTEN_FREE, r.isGlutenFree() ? 1 : 0);
            v.put(C_HALAL, r.isHalal() ? 1 : 0);
            v.put(C_FAVOURITE, r.isFavourite() ? 1 : 0);
            v.put(C_USER_CREATED, r.isUserCreated() ? 1 : 0);
            long id = db.insertOrThrow(T_RECIPES, null, v);

            for (int i = 0; i < r.getIngredients().size(); i++) {
                ContentValues iv = new ContentValues();
                iv.put(C_RECIPE_ID, id);
                iv.put(C_POSITION, i);
                iv.put(C_NAME, r.getIngredients().get(i));
                db.insertOrThrow(T_INGREDIENTS, null, iv);
            }
            for (int i = 0; i < r.getSteps().size(); i++) {
                ContentValues sv = new ContentValues();
                sv.put(C_RECIPE_ID, id);
                sv.put(C_POSITION, i);
                sv.put(C_TEXT, r.getSteps().get(i));
                db.insertOrThrow(T_STEPS, null, sv);
            }
            db.setTransactionSuccessful();
            r.setId(id);
            return id;
        } finally {
            db.endTransaction();
        }
    }
}

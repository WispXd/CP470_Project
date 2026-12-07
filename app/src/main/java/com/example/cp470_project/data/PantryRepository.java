package com.example.cp470_project.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import com.example.cp470_project.logic.Ingredients;
import com.example.cp470_project.model.PantryItem;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static com.example.cp470_project.data.DatabaseHelper.C_ADDED_AT;
import static com.example.cp470_project.data.DatabaseHelper.C_ID;
import static com.example.cp470_project.data.DatabaseHelper.C_NAME;
import static com.example.cp470_project.data.DatabaseHelper.T_PANTRY;

/** Reads and writes the user's pantry (ingredients they currently have). */
public class PantryRepository {

    private final DatabaseHelper helper;

    public PantryRepository(Context context) {
        this(DatabaseHelper.getInstance(context));
    }

    /** Lets tests pass in an in-memory database. */
    PantryRepository(DatabaseHelper helper) {
        this.helper = helper;
    }

    public List<PantryItem> getAll() {
        List<PantryItem> items = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query(T_PANTRY, null, null, null,
                null, null, C_NAME + " COLLATE NOCASE")) {
            int idCol = c.getColumnIndexOrThrow(C_ID);
            int nameCol = c.getColumnIndexOrThrow(C_NAME);
            int addedCol = c.getColumnIndexOrThrow(C_ADDED_AT);
            while (c.moveToNext()) {
                items.add(new PantryItem(c.getLong(idCol), c.getString(nameCol), c.getLong(addedCol)));
            }
        }
        return items;
    }

    public List<String> getNames() {
        List<String> names = new ArrayList<>();
        for (PantryItem item : getAll()) {
            names.add(item.getName());
        }
        return names;
    }

    public int count() {
        return (int) DatabaseUtils.queryNumEntries(helper.getReadableDatabase(), T_PANTRY);
    }

    /** Stores the normalised name so "Eggs" and "egg" don't create duplicates. @return true if new. */
    public boolean add(String name) {
        String normalized = Ingredients.normalize(name);
        if (normalized.isEmpty()) {
            return false;
        }
        ContentValues v = new ContentValues();
        v.put(C_NAME, normalized);
        v.put(C_ADDED_AT, System.currentTimeMillis());
        return helper.getWritableDatabase()
                .insertWithOnConflict(T_PANTRY, null, v, SQLiteDatabase.CONFLICT_IGNORE) != -1;
    }

    /** @return how many of the names were newly added. */
    public int addAll(Collection<String> names) {
        SQLiteDatabase db = helper.getWritableDatabase();
        int added = 0;
        db.beginTransaction();
        try {
            for (String name : names) {
                if (add(name)) {
                    added++;
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return added;
    }

    /** @return the item, or null if it no longer exists. */
    public PantryItem getById(long id) {
        try (Cursor c = helper.getReadableDatabase().query(T_PANTRY, null, C_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            if (!c.moveToFirst()) {
                return null;
            }
            return new PantryItem(c.getLong(c.getColumnIndexOrThrow(C_ID)),
                    c.getString(c.getColumnIndexOrThrow(C_NAME)),
                    c.getLong(c.getColumnIndexOrThrow(C_ADDED_AT)));
        }
    }

    /**
     * Changes an ingredient's name (e.g. fixing a scan that said "bell pepper" for a chilli).
     *
     * @return false if the new name is blank or another pantry item already has it.
     */
    public boolean rename(long id, String newName) {
        String normalized = Ingredients.normalize(newName);
        if (normalized.isEmpty()) {
            return false;
        }
        ContentValues v = new ContentValues();
        v.put(C_NAME, normalized);
        // Names are UNIQUE: CONFLICT_IGNORE turns a duplicate into "0 rows changed" instead of a crash.
        return helper.getWritableDatabase().updateWithOnConflict(T_PANTRY, v, C_ID + " = ?",
                new String[]{String.valueOf(id)}, SQLiteDatabase.CONFLICT_IGNORE) > 0;
    }

    public void delete(long id) {
        helper.getWritableDatabase().delete(T_PANTRY, C_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public void clear() {
        helper.getWritableDatabase().delete(T_PANTRY, null, null);
    }
}

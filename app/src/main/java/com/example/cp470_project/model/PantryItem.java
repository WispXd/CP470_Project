package com.example.cp470_project.model;

/** An ingredient the user currently has (scanned or typed in). */
public class PantryItem {
    private final long id;
    private final String name;
    private final long addedAt;

    public PantryItem(long id, String name, long addedAt) {
        this.id = id;
        this.name = name;
        this.addedAt = addedAt;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public long getAddedAt() { return addedAt; }
}

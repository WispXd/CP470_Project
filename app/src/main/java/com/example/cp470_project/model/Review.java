package com.example.cp470_project.model;

/** A user's rating (1-5) and thoughts about a recipe after cooking it. */
public class Review {
    private final long id;
    private final long recipeId;
    private final int rating;
    private final String comment;
    private final long createdAt;

    public Review(long id, long recipeId, int rating, String comment, long createdAt) {
        this.id = id;
        this.recipeId = recipeId;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public long getRecipeId() { return recipeId; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public long getCreatedAt() { return createdAt; }
}

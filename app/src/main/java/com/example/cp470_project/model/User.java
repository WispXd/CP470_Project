package com.example.cp470_project.model;

/** A signed-up user's profile. The password hash stays inside UserStore and is never exposed. */
public class User {

    private final String username;
    private final String displayName;
    private final String email;
    private final long createdAt;

    public User(String username, String displayName, String email, long createdAt) {
        this.username = username;
        this.displayName = displayName;
        this.email = email;
        this.createdAt = createdAt;
    }

    public String getUsername() {
        return username;
    }

    /** Falls back to the username if no name was given. */
    public String getDisplayName() {
        return displayName == null || displayName.isEmpty() ? username : displayName;
    }

    public String getEmail() {
        return email == null ? "" : email;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}

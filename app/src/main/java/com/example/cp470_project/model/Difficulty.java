package com.example.cp470_project.model;

/** How hard a recipe is to cook. Used by the recipe filters. */
public enum Difficulty {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard");

    private final String label;

    Difficulty(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Parses either the enum name ("MEDIUM") or the label ("Medium"); defaults to EASY. */
    public static Difficulty fromString(String value) {
        if (value != null) {
            for (Difficulty d : values()) {
                if (d.name().equalsIgnoreCase(value) || d.label.equalsIgnoreCase(value)) {
                    return d;
                }
            }
        }
        return EASY;
    }
}

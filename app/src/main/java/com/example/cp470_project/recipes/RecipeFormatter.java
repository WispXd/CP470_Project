package com.example.cp470_project.recipes;

import android.content.Context;
import android.text.TextUtils;

import com.example.cp470_project.R;
import com.example.cp470_project.logic.Ingredients;
import com.example.cp470_project.model.Recipe;

import java.util.ArrayList;
import java.util.List;

/** Shared display strings for recipes (used by the list and detail screens). */
final class RecipeFormatter {

    private RecipeFormatter() {
    }

    static String meta(Context context, Recipe recipe) {
        return context.getString(R.string.recipe_meta, recipe.getCuisine(),
                recipe.getDifficulty().getLabel(), recipe.getCookTimeMinutes());
    }

    static String dietTags(Context context, Recipe recipe) {
        List<String> tags = new ArrayList<>();
        if (recipe.isVegetarian()) tags.add(context.getString(R.string.filter_vegetarian));
        if (recipe.isGlutenFree()) tags.add(context.getString(R.string.filter_gluten_free));
        if (recipe.isHalal()) tags.add(context.getString(R.string.filter_halal));
        return TextUtils.join(" · ", tags);
    }

    static String joinDisplay(List<String> ingredients, String separator) {
        List<String> display = new ArrayList<>();
        for (String ingredient : ingredients) {
            display.add(Ingredients.display(ingredient));
        }
        return TextUtils.join(separator, display);
    }
}

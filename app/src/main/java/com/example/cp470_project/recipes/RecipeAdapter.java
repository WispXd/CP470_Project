package com.example.cp470_project.recipes;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.example.cp470_project.R;
import com.example.cp470_project.model.Recipe;
import com.example.cp470_project.model.RecipeMatch;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;

/** Fills the recipe ListView: one card per recipe, with how many ingredients you already have. */
class RecipeAdapter extends BaseAdapter {

    private final List<RecipeMatch> items = new ArrayList<>();

    void submit(List<RecipeMatch> matches) {
        items.clear();
        items.addAll(matches);
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public RecipeMatch getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).getRecipe().getId();
    }

    @Override
    public boolean hasStableIds() {
        return true;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder h;
        if (convertView == null) {
            convertView = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recipe, parent, false);
            h = new ViewHolder(convertView);
            convertView.setTag(h);
        } else {
            h = (ViewHolder) convertView.getTag();
        }

        RecipeMatch match = getItem(position);
        Recipe recipe = match.getRecipe();
        Context context = parent.getContext();

        h.name.setText(recipe.getName());
        h.favourite.setVisibility(recipe.isFavourite() ? View.VISIBLE : View.GONE);
        h.meta.setText(RecipeFormatter.meta(context, recipe));

        String tags = RecipeFormatter.dietTags(context, recipe);
        h.tags.setText(tags);
        h.tags.setVisibility(tags.isEmpty() ? View.GONE : View.VISIBLE);

        h.progress.setProgress((int) Math.round(match.getScore() * 100));
        int total = recipe.getIngredients().size();
        h.match.setText(match.canMakeNow()
                ? context.getString(R.string.recipe_have_all)
                : context.getString(R.string.recipe_have_some, match.getHave().size(), total));

        if (match.getMissing().isEmpty()) {
            h.missing.setVisibility(View.GONE);
        } else {
            h.missing.setVisibility(View.VISIBLE);
            h.missing.setText(context.getString(R.string.recipe_missing,
                    RecipeFormatter.joinDisplay(match.getMissing(), ", ")));
        }
        return convertView;
    }

    /** Remembers a row's views so ListView can reuse rows without calling findViewById again. */
    private static class ViewHolder {
        final TextView name;
        final TextView favourite;
        final TextView meta;
        final TextView tags;
        final LinearProgressIndicator progress;
        final TextView match;
        final TextView missing;

        ViewHolder(View v) {
            name = v.findViewById(R.id.recipe_name);
            favourite = v.findViewById(R.id.recipe_favourite);
            meta = v.findViewById(R.id.recipe_meta);
            tags = v.findViewById(R.id.recipe_tags);
            progress = v.findViewById(R.id.recipe_match_progress);
            match = v.findViewById(R.id.recipe_match);
            missing = v.findViewById(R.id.recipe_missing);
        }
    }
}

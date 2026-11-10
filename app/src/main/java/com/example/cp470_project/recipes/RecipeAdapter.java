package com.example.cp470_project.recipes;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cp470_project.R;
import com.example.cp470_project.model.Recipe;
import com.example.cp470_project.model.RecipeMatch;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;

class RecipeAdapter extends RecyclerView.Adapter<RecipeAdapter.ViewHolder> {

    interface Listener {
        void onRecipeClick(Recipe recipe);
    }

    private final List<RecipeMatch> items = new ArrayList<>();
    private final Listener listener;

    RecipeAdapter(Listener listener) {
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    void submit(List<RecipeMatch> matches) {
        items.clear();
        items.addAll(matches);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recipe, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        RecipeMatch match = items.get(position);
        Recipe recipe = match.getRecipe();
        Context context = h.itemView.getContext();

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

        h.itemView.setOnClickListener(v -> listener.onRecipeClick(recipe));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView favourite;
        final TextView meta;
        final TextView tags;
        final LinearProgressIndicator progress;
        final TextView match;
        final TextView missing;

        ViewHolder(View v) {
            super(v);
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

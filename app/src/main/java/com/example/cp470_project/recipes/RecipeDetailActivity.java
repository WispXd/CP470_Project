package com.example.cp470_project.recipes;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import com.example.cp470_project.BaseActivity;
import com.example.cp470_project.R;

/** Phone screen for one recipe. All the content lives in {@link RecipeDetailFragment}. */
public class RecipeDetailActivity extends BaseActivity implements RecipeDetailFragment.Host {

    private static final String EXTRA_RECIPE_ID = "recipe_id";

    public static Intent newIntent(Context context, long recipeId) {
        return new Intent(context, RecipeDetailActivity.class).putExtra(EXTRA_RECIPE_ID, recipeId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recipe_detail);
        setUpToolbar("", true);

        // After rotation the FragmentManager restores the fragment itself, so only add it the first time.
        if (savedInstanceState == null) {
            long recipeId = getIntent().getLongExtra(EXTRA_RECIPE_ID, -1);
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.recipe_detail_container, RecipeDetailFragment.newInstance(recipeId, false))
                    .commit();
        }
    }

    @Override
    protected int getHelpTextRes() {
        return R.string.help_recipe_detail;
    }

    @Override
    protected int getVersionTextRes() {
        return R.string.version_recipe_detail;
    }

    @Override
    public void onRecipeChanged() {
        // Nothing to refresh: the list underneath reloads itself when we go back.
    }

    @Override
    public void onRecipeDeleted() {
        finish();
    }
}

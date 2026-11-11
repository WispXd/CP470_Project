package com.example.cp470_project.recipes;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CompoundButton;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cp470_project.BaseActivity;
import com.example.cp470_project.R;
import com.example.cp470_project.data.PantryRepository;
import com.example.cp470_project.data.RecipeRepository;
import com.example.cp470_project.logic.RecipeFilter;
import com.example.cp470_project.logic.RecipeMatcher;
import com.example.cp470_project.model.Difficulty;
import com.example.cp470_project.model.Recipe;
import com.example.cp470_project.model.RecipeMatch;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Recipes ranked by how well they match the pantry, with cuisine/difficulty/time/diet filters. */
public class RecipeListActivity extends BaseActivity {

    private static final String EXTRA_FAVOURITES_ONLY = "favourites_only";
    /** Max cook time for each entry of R.array.time_filters (0 = any). */
    private static final int[] TIME_LIMITS = {0, 15, 30, 60};

    public static Intent newIntent(Context context, boolean favouritesOnly) {
        return new Intent(context, RecipeListActivity.class)
                .putExtra(EXTRA_FAVOURITES_ONLY, favouritesOnly);
    }

    private RecipeRepository recipeRepository;
    private PantryRepository pantryRepository;
    private RecipeAdapter adapter;
    private TextView emptyView;
    private Spinner cuisineSpinner;
    private Spinner difficultySpinner;
    private Spinner timeSpinner;
    private Chip readyChip;
    private Chip favouritesChip;
    private Chip vegetarianChip;
    private Chip glutenFreeChip;
    private Chip halalChip;

    private List<Recipe> recipes = new ArrayList<>();
    private List<String> pantry = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recipe_list);
        boolean favouritesOnly = getIntent().getBooleanExtra(EXTRA_FAVOURITES_ONLY, false);
        setUpToolbar(getString(favouritesOnly ? R.string.favourites_title : R.string.recipes_title), true);

        recipeRepository = new RecipeRepository(this);
        pantryRepository = new PantryRepository(this);

        emptyView = findViewById(R.id.recipe_empty);
        cuisineSpinner = findViewById(R.id.spinner_cuisine);
        difficultySpinner = findViewById(R.id.spinner_difficulty);
        timeSpinner = findViewById(R.id.spinner_time);
        readyChip = findViewById(R.id.chip_ready);
        favouritesChip = findViewById(R.id.chip_favourites);
        vegetarianChip = findViewById(R.id.chip_vegetarian);
        glutenFreeChip = findViewById(R.id.chip_gluten_free);
        halalChip = findViewById(R.id.chip_halal);

        RecyclerView list = findViewById(R.id.recipe_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RecipeAdapter(recipe ->
                startActivity(RecipeDetailActivity.newIntent(this, recipe.getId())));
        list.setAdapter(adapter);

        setSpinnerItems(difficultySpinner, Arrays.asList(getResources().getStringArray(R.array.difficulty_filters)));
        setSpinnerItems(timeSpinner, Arrays.asList(getResources().getStringArray(R.array.time_filters)));

        AdapterView.OnItemSelectedListener spinnerListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };
        cuisineSpinner.setOnItemSelectedListener(spinnerListener);
        difficultySpinner.setOnItemSelectedListener(spinnerListener);
        timeSpinner.setOnItemSelectedListener(spinnerListener);

        favouritesChip.setChecked(favouritesOnly);
        CompoundButton.OnCheckedChangeListener chipListener = (button, checked) -> applyFilters();
        for (Chip chip : new Chip[]{readyChip, favouritesChip, vegetarianChip, glutenFreeChip, halalChip}) {
            chip.setOnCheckedChangeListener(chipListener);
        }

        findViewById(R.id.fab_add_recipe).setOnClickListener(v ->
                startActivity(new Intent(this, AddRecipeActivity.class)));
    }

    @Override
    protected int getHelpTextRes() {
        return R.string.help_recipe_list;
    }

    @Override
    protected int getVersionTextRes() {
        return R.string.version_recipe_list;
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload every time: favourites, pantry or recipes may have changed on another screen.
        recipes = recipeRepository.getAll();
        pantry = pantryRepository.getNames();
        refreshCuisineOptions();
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setSubtitle(getString(R.string.pantry_count, pantry.size()));
        }
        applyFilters();
    }

    private void refreshCuisineOptions() {
        Object current = cuisineSpinner.getSelectedItemPosition() > 0 ? cuisineSpinner.getSelectedItem() : null;
        List<String> options = new ArrayList<>();
        options.add(getString(R.string.filter_any_cuisine));
        options.addAll(recipeRepository.getCuisines());
        setSpinnerItems(cuisineSpinner, options);
        int index = current == null ? 0 : options.indexOf(current.toString());
        cuisineSpinner.setSelection(Math.max(index, 0), false);
    }

    private void setSpinnerItems(Spinner spinner, List<String> items) {
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, items);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(a);
    }

    private RecipeFilter buildFilter() {
        RecipeFilter filter = new RecipeFilter()
                .setReadyToCookOnly(readyChip.isChecked())
                .setFavouritesOnly(favouritesChip.isChecked())
                .setVegetarian(vegetarianChip.isChecked())
                .setGlutenFree(glutenFreeChip.isChecked())
                .setHalal(halalChip.isChecked());

        int cuisinePos = cuisineSpinner.getSelectedItemPosition();
        if (cuisinePos > 0) {
            filter.setCuisine(cuisineSpinner.getSelectedItem().toString());
        }
        int difficultyPos = difficultySpinner.getSelectedItemPosition();
        if (difficultyPos > 0) {
            filter.setDifficulty(Difficulty.values()[difficultyPos - 1]);
        }
        int timePos = timeSpinner.getSelectedItemPosition();
        if (timePos >= 0 && timePos < TIME_LIMITS.length) {
            filter.setMaxMinutes(TIME_LIMITS[timePos]);
        }
        return filter;
    }

    private void applyFilters() {
        List<RecipeMatch> results = new RecipeMatcher(pantry).rank(recipes, buildFilter());
        adapter.submit(results);
        emptyView.setVisibility(results.isEmpty() ? View.VISIBLE : View.GONE);
    }
}

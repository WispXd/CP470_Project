package com.example.cp470_project.recipes;

import android.content.Context;
import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CompoundButton;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.fragment.app.Fragment;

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

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Recipes ranked by how well they match the pantry, with cuisine/difficulty/time/diet filters.
 *
 * <p>The list is read from the database by {@link LoadRecipesTask} (an AsyncTask) while a progress
 * bar shows. Tapping a recipe shows a {@link RecipeDetailFragment}: in its own screen on phones,
 * or beside the list on tablets (layout-sw600dp).
 */
public class RecipeListActivity extends BaseActivity implements RecipeDetailFragment.Host {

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
    private View loadingView;
    /** Tablet only: the "pick a recipe" message behind the detail pane. Null on phones. */
    private View detailPlaceholder;
    private boolean twoPane;
    private LoadRecipesTask loadTask;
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
        loadingView = findViewById(R.id.recipe_loading);
        detailPlaceholder = findViewById(R.id.recipe_detail_placeholder);
        // The detail pane only exists in the tablet layout.
        twoPane = findViewById(R.id.recipe_detail_container) != null;
        if (twoPane) {
            updatePlaceholder();
        }
        cuisineSpinner = findViewById(R.id.spinner_cuisine);
        difficultySpinner = findViewById(R.id.spinner_difficulty);
        timeSpinner = findViewById(R.id.spinner_time);
        readyChip = findViewById(R.id.chip_ready);
        favouritesChip = findViewById(R.id.chip_favourites);
        vegetarianChip = findViewById(R.id.chip_vegetarian);
        glutenFreeChip = findViewById(R.id.chip_gluten_free);
        halalChip = findViewById(R.id.chip_halal);

        ListView list = findViewById(R.id.recipe_list);
        adapter = new RecipeAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> showRecipe(id));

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
        reload();
    }

    @Override
    protected void onDestroy() {
        if (loadTask != null) {
            loadTask.cancel(true);
            loadTask = null;
        }
        super.onDestroy();
    }

    /** Starts reading recipes and the pantry in the background (see LoadRecipesTask). */
    private void reload() {
        if (loadTask != null) {
            loadTask.cancel(true);
        }
        loadTask = new LoadRecipesTask(this);
        loadTask.execute();
    }

    private void showLoading(boolean loading) {
        loadingView.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (loading) {
            emptyView.setVisibility(View.GONE); // don't flash "no recipes" before they arrive
        }
    }

    /** Called on the main thread when LoadRecipesTask has finished. */
    private void onRecipesLoaded(LoadResult result) {
        loadTask = null;
        recipes = result.recipes;
        pantry = result.pantry;
        refreshCuisineOptions(result.cuisines);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setSubtitle(getString(R.string.pantry_count, pantry.size()));
        }
        showLoading(false);
        applyFilters();
    }

    private void showRecipe(long recipeId) {
        if (twoPane) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.recipe_detail_container, RecipeDetailFragment.newInstance(recipeId, true))
                    .commit();
            detailPlaceholder.setVisibility(View.GONE);
        } else {
            startActivity(RecipeDetailActivity.newIntent(this, recipeId));
        }
    }

    private void updatePlaceholder() {
        Fragment shown = getSupportFragmentManager().findFragmentById(R.id.recipe_detail_container);
        detailPlaceholder.setVisibility(shown == null ? View.VISIBLE : View.GONE);
    }

    // ---- RecipeDetailFragment.Host (only called on tablets, where the fragment is beside the list) ----

    @Override
    public void onRecipeChanged() {
        reload(); // e.g. the favourite heart changed
    }

    @Override
    public void onRecipeDeleted() {
        Fragment shown = getSupportFragmentManager().findFragmentById(R.id.recipe_detail_container);
        if (shown != null) {
            // commit() (not commitNow) because this can be called while the fragment is resuming.
            getSupportFragmentManager().beginTransaction().remove(shown).commit();
        }
        detailPlaceholder.setVisibility(View.VISIBLE);
        reload();
    }

    private void refreshCuisineOptions(List<String> cuisines) {
        Object current = cuisineSpinner.getSelectedItemPosition() > 0 ? cuisineSpinner.getSelectedItem() : null;
        List<String> options = new ArrayList<>();
        options.add(getString(R.string.filter_any_cuisine));
        options.addAll(cuisines);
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
        // While still loading, an empty list just means "not here yet", so keep the message hidden.
        boolean loading = loadTask != null;
        emptyView.setVisibility(results.isEmpty() && !loading ? View.VISIBLE : View.GONE);
    }

    // ---- Background loading ----

    /** Everything the list needs, read in one go. */
    private static class LoadResult {
        final List<Recipe> recipes;
        final List<String> pantry;
        final List<String> cuisines;

        LoadResult(List<Recipe> recipes, List<String> pantry, List<String> cuisines) {
            this.recipes = recipes;
            this.pantry = pantry;
            this.cuisines = cuisines;
        }
    }

    /**
     * Reads recipes, pantry and cuisines on a background thread so the screen doesn't freeze, then
     * hands them to the activity on the main thread.
     *
     * <p>It is static and only keeps a WeakReference to the activity, so a rotation or Back while it
     * runs can't leak the old activity. AsyncTask is deprecated in newer Android versions but is
     * required by the course; the replacement would be an Executor plus a Handler.
     */
    @SuppressWarnings("deprecation")
    private static class LoadRecipesTask extends AsyncTask<Void, Void, LoadResult> {

        private final WeakReference<RecipeListActivity> activityRef;
        private final RecipeRepository recipeRepository;
        private final PantryRepository pantryRepository;

        LoadRecipesTask(RecipeListActivity activity) {
            activityRef = new WeakReference<>(activity);
            recipeRepository = activity.recipeRepository;
            pantryRepository = activity.pantryRepository;
        }

        @Override
        protected void onPreExecute() {
            RecipeListActivity activity = activityRef.get();
            if (activity != null) {
                activity.showLoading(true);
            }
        }

        @Override
        protected LoadResult doInBackground(Void... unused) {
            return new LoadResult(recipeRepository.getAll(), pantryRepository.getNames(),
                    recipeRepository.getCuisines());
        }

        @Override
        protected void onPostExecute(LoadResult result) {
            RecipeListActivity activity = activityRef.get();
            if (activity != null && !activity.isFinishing() && !activity.isDestroyed()) {
                activity.onRecipesLoaded(result);
            }
        }
    }
}

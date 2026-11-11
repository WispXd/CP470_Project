package com.example.cp470_project.recipes;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.ColorRes;
import androidx.appcompat.app.ActionBar;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;

import com.example.cp470_project.BaseActivity;
import com.example.cp470_project.R;
import com.example.cp470_project.cooking.CookingModeActivity;
import com.example.cp470_project.data.PantryRepository;
import com.example.cp470_project.data.RecipeRepository;
import com.example.cp470_project.logic.Ingredients;
import com.example.cp470_project.logic.RecipeMatcher;
import com.example.cp470_project.model.Recipe;
import com.example.cp470_project.model.RecipeMatch;
import com.example.cp470_project.model.Review;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

/** Full recipe: have/missing ingredients, steps, favourite, share, reviews and "start cooking". */
public class RecipeDetailActivity extends BaseActivity {

    private static final String EXTRA_RECIPE_ID = "recipe_id";

    public static Intent newIntent(Context context, long recipeId) {
        return new Intent(context, RecipeDetailActivity.class).putExtra(EXTRA_RECIPE_ID, recipeId);
    }

    private RecipeRepository recipeRepository;
    private PantryRepository pantryRepository;
    private long recipeId;
    private Recipe recipe;
    private RecipeMatch match;

    private TextView metaView;
    private TextView tagsView;
    private TextView ratingView;
    private LinearLayout ingredientsContainer;
    private LinearLayout stepsContainer;
    private LinearLayout reviewsContainer;
    private MaterialButton favouriteButton;
    private View deleteButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recipe_detail);
        setUpToolbar("", true);

        recipeRepository = new RecipeRepository(this);
        pantryRepository = new PantryRepository(this);
        recipeId = getIntent().getLongExtra(EXTRA_RECIPE_ID, -1);

        metaView = findViewById(R.id.detail_meta);
        tagsView = findViewById(R.id.detail_tags);
        ratingView = findViewById(R.id.detail_rating);
        ingredientsContainer = findViewById(R.id.detail_ingredients);
        stepsContainer = findViewById(R.id.detail_steps);
        reviewsContainer = findViewById(R.id.detail_reviews);
        favouriteButton = findViewById(R.id.btn_favourite);
        deleteButton = findViewById(R.id.btn_delete_recipe);

        findViewById(R.id.btn_start_cooking).setOnClickListener(v ->
                startActivity(CookingModeActivity.newIntent(this, recipeId)));
        favouriteButton.setOnClickListener(v -> toggleFavourite());
        findViewById(R.id.btn_share).setOnClickListener(v -> share());
        findViewById(R.id.btn_write_review).setOnClickListener(v ->
                ReviewDialog.show(getSupportFragmentManager(), recipeId));
        // Registered on every onCreate, so it still works after rotation.
        ReviewDialog.setOnClosedListener(this, this::loadReviews);
        deleteButton.setOnClickListener(v -> confirmDelete());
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
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        recipe = recipeRepository.getById(recipeId);
        if (recipe == null) {
            Toast.makeText(this, R.string.detail_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        match = new RecipeMatcher(pantryRepository.getNames()).match(recipe);

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(recipe.getName());
        }
        metaView.setText(RecipeFormatter.meta(this, recipe));
        String tags = RecipeFormatter.dietTags(this, recipe);
        tagsView.setText(tags);
        tagsView.setVisibility(tags.isEmpty() ? View.GONE : View.VISIBLE);

        ingredientsContainer.removeAllViews();
        for (String ingredient : recipe.getIngredients()) {
            String display = Ingredients.display(ingredient);
            if (!match.getHave().contains(ingredient)) {
                addRow(ingredientsContainer, getString(R.string.detail_missing, display), R.color.ingredient_missing);
            } else if (Ingredients.isStaple(Ingredients.normalize(ingredient))) {
                addRow(ingredientsContainer, getString(R.string.detail_staple, display), R.color.ingredient_have);
            } else {
                addRow(ingredientsContainer, getString(R.string.detail_have, display), R.color.ingredient_have);
            }
        }

        stepsContainer.removeAllViews();
        List<String> steps = recipe.getSteps();
        for (int i = 0; i < steps.size(); i++) {
            addRow(stepsContainer, getString(R.string.detail_step, i + 1, steps.get(i)), 0);
        }

        updateFavouriteButton();
        deleteButton.setVisibility(recipe.isUserCreated() ? View.VISIBLE : View.GONE);
        loadReviews();
    }

    private void loadReviews() {
        List<Review> reviews = recipeRepository.getReviews(recipeId);
        reviewsContainer.removeAllViews();
        if (reviews.isEmpty()) {
            ratingView.setVisibility(View.GONE);
            addRow(reviewsContainer, getString(R.string.detail_no_reviews), 0);
            return;
        }
        int sum = 0;
        DateFormat dateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM);
        for (Review review : reviews) {
            sum += review.getRating();
            StringBuilder text = new StringBuilder()
                    .append(stars(review.getRating()))
                    .append("   ")
                    .append(dateFormat.format(new Date(review.getCreatedAt())));
            if (review.getComment() != null && !review.getComment().isEmpty()) {
                text.append('\n').append(review.getComment());
            }
            addRow(reviewsContainer, text, 0);
        }
        ratingView.setVisibility(View.VISIBLE);
        ratingView.setText(getString(R.string.detail_rating, (float) sum / reviews.size(), reviews.size()));
    }

    private static String stars(int rating) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            sb.append(i <= rating ? '★' : '☆');
        }
        return sb.toString();
    }

    private void addRow(LinearLayout container, CharSequence text, @ColorRes int color) {
        TextView row = new TextView(this);
        TextViewCompat.setTextAppearance(row, com.google.android.material.R.style.TextAppearance_Material3_BodyLarge);
        int pad = Math.round(4 * getResources().getDisplayMetrics().density);
        row.setPadding(0, pad, 0, pad);
        row.setText(text);
        if (color != 0) {
            row.setTextColor(ContextCompat.getColor(this, color));
        }
        container.addView(row);
    }

    private void toggleFavourite() {
        boolean newValue = !recipe.isFavourite();
        recipeRepository.setFavourite(recipeId, newValue);
        recipe.setFavourite(newValue);
        updateFavouriteButton();
    }

    private void updateFavouriteButton() {
        favouriteButton.setText(recipe.isFavourite()
                ? R.string.detail_favourite_remove : R.string.detail_favourite_add);
    }

    /** Shares the recipe plus a shopping list of missing ingredients (works with any messaging/notes app). */
    private void share() {
        String text = getString(R.string.share_text, recipe.getName(),
                RecipeFormatter.meta(this, recipe),
                "• " + RecipeFormatter.joinDisplay(recipe.getIngredients(), "\n• "));
        if (!match.getMissing().isEmpty()) {
            text += getString(R.string.share_shopping_list,
                    "• " + RecipeFormatter.joinDisplay(match.getMissing(), "\n• "));
        }
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, recipe.getName())
                .putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(send, getString(R.string.share_chooser)));
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setMessage(R.string.detail_delete_confirm)
                .setPositiveButton(R.string.action_delete, (d, w) -> {
                    recipeRepository.delete(recipeId);
                    finish();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}

package com.example.cp470_project.recipes;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.Spinner;
import android.widget.Toast;

import com.example.cp470_project.BaseActivity;
import com.example.cp470_project.R;
import com.example.cp470_project.data.RecipeRepository;
import com.example.cp470_project.logic.Ingredients;
import com.example.cp470_project.model.Difficulty;
import com.example.cp470_project.model.Recipe;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

/** Lets the user store their own recipe so it shows up in matching and cooking mode. */
public class AddRecipeActivity extends BaseActivity {

    private TextInputEditText nameInput;
    private TextInputEditText cuisineInput;
    private TextInputEditText timeInput;
    private TextInputEditText ingredientsInput;
    private TextInputEditText stepsInput;
    private TextInputLayout nameLayout;
    private TextInputLayout timeLayout;
    private TextInputLayout ingredientsLayout;
    private TextInputLayout stepsLayout;
    private Spinner difficultySpinner;
    private CheckBox vegetarianCheck;
    private CheckBox glutenFreeCheck;
    private CheckBox halalCheck;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_recipe);
        setUpToolbar(getString(R.string.add_title), true);

        nameInput = findViewById(R.id.input_name);
        cuisineInput = findViewById(R.id.input_cuisine);
        timeInput = findViewById(R.id.input_time);
        ingredientsInput = findViewById(R.id.input_ingredients);
        stepsInput = findViewById(R.id.input_steps);
        nameLayout = findViewById(R.id.layout_name);
        timeLayout = findViewById(R.id.layout_time);
        ingredientsLayout = findViewById(R.id.layout_ingredients);
        stepsLayout = findViewById(R.id.layout_steps);
        difficultySpinner = findViewById(R.id.spinner_add_difficulty);
        vegetarianCheck = findViewById(R.id.check_vegetarian);
        glutenFreeCheck = findViewById(R.id.check_gluten_free);
        halalCheck = findViewById(R.id.check_halal);

        ArrayAdapter<CharSequence> difficultyAdapter = ArrayAdapter.createFromResource(
                this, R.array.difficulty_options, android.R.layout.simple_spinner_item);
        difficultyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        difficultySpinner.setAdapter(difficultyAdapter);

        findViewById(R.id.btn_save_recipe).setOnClickListener(v -> save());
    }

    @Override
    protected int getHelpTextRes() {
        return R.string.help_add_recipe;
    }

    @Override
    protected int getVersionTextRes() {
        return R.string.version_add_recipe;
    }

    private static String text(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    private void save() {
        nameLayout.setError(null);
        timeLayout.setError(null);
        ingredientsLayout.setError(null);
        stepsLayout.setError(null);

        String name = text(nameInput);
        String cuisine = text(cuisineInput);
        List<String> ingredients = Ingredients.parseList(text(ingredientsInput));
        List<String> steps = Ingredients.parseLines(text(stepsInput));
        int minutes = 0;
        try {
            minutes = Integer.parseInt(text(timeInput));
        } catch (NumberFormatException ignored) {
            // handled below
        }

        boolean valid = true;
        if (name.isEmpty()) {
            nameLayout.setError(getString(R.string.add_error_name));
            valid = false;
        }
        if (minutes <= 0) {
            timeLayout.setError(getString(R.string.add_error_time));
            valid = false;
        }
        if (ingredients.isEmpty()) {
            ingredientsLayout.setError(getString(R.string.add_error_ingredients));
            valid = false;
        }
        if (steps.isEmpty()) {
            stepsLayout.setError(getString(R.string.add_error_steps));
            valid = false;
        }
        if (!valid) {
            return;
        }

        Recipe recipe = new Recipe.Builder(name)
                .cuisine(cuisine.isEmpty() ? getString(R.string.add_default_cuisine) : Ingredients.display(cuisine))
                .difficulty(Difficulty.values()[difficultySpinner.getSelectedItemPosition()])
                .cookTime(minutes)
                .diet(vegetarianCheck.isChecked(), glutenFreeCheck.isChecked(), halalCheck.isChecked())
                .ingredients(ingredients)
                .steps(steps)
                .userCreated(true)
                .build();
        long id = new RecipeRepository(this).insert(recipe);

        Toast.makeText(this, R.string.add_saved, Toast.LENGTH_SHORT).show();
        startActivity(RecipeDetailActivity.newIntent(this, id));
        finish();
    }
}

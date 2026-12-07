package com.example.cp470_project;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import com.example.cp470_project.auth.LoginActivity;
import com.example.cp470_project.auth.ProfileActivity;
import com.example.cp470_project.auth.UserStore;
import com.example.cp470_project.data.PantryRepository;
import com.example.cp470_project.data.RecipeRepository;
import com.example.cp470_project.logic.RecipeMatcher;
import com.example.cp470_project.model.Recipe;
import com.example.cp470_project.model.User;
import com.example.cp470_project.pantry.PantryActivity;
import com.example.cp470_project.recipes.AddRecipeActivity;
import com.example.cp470_project.recipes.RecipeListActivity;
import com.example.cp470_project.scan.ScanActivity;

import java.util.List;

/** Home dashboard: entry point to every feature plus a quick "what can I cook" summary. */
public class MainActivity extends BaseActivity {

    private PantryRepository pantryRepository;
    private RecipeRepository recipeRepository;
    private TextView summary;
    private TextView greeting;
    private UserStore userStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userStore = new UserStore(this);
        if (!userStore.isLoggedIn()) {
            // Opened without signing in (e.g. from Android Studio's Run button): go to login.
            startActivity(LoginActivity.newSignedOutIntent(this));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        setUpToolbar(getString(R.string.app_name), false);

        pantryRepository = new PantryRepository(this);
        recipeRepository = new RecipeRepository(this);
        summary = findViewById(R.id.home_summary);
        greeting = findViewById(R.id.home_greeting);

        findViewById(R.id.btn_scan).setOnClickListener(v ->
                startActivity(new Intent(this, ScanActivity.class)));
        findViewById(R.id.btn_pantry).setOnClickListener(v ->
                startActivity(new Intent(this, PantryActivity.class)));
        findViewById(R.id.btn_recipes).setOnClickListener(v ->
                startActivity(RecipeListActivity.newIntent(this, false)));
        findViewById(R.id.btn_favourites).setOnClickListener(v ->
                startActivity(RecipeListActivity.newIntent(this, true)));
        findViewById(R.id.btn_add_recipe).setOnClickListener(v ->
                startActivity(new Intent(this, AddRecipeActivity.class)));
        findViewById(R.id.btn_account).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
    }

    @Override
    protected int getHelpTextRes() {
        return R.string.help_main;
    }

    @Override
    protected int getVersionTextRes() {
        return R.string.version_main;
    }

    @Override
    protected void onResume() {
        super.onResume();
        User user = userStore.getCurrentUser();
        if (user == null) {
            // Signed out or account deleted while this screen was in the background.
            startActivity(LoginActivity.newSignedOutIntent(this));
            finish();
            return;
        }
        // Refreshed every time, so a name changed on the profile screen shows up straight away.
        greeting.setText(getString(R.string.home_greeting, user.getDisplayName()));

        List<String> pantry = pantryRepository.getNames();
        if (pantry.isEmpty()) {
            summary.setText(R.string.home_summary_empty);
            return;
        }
        RecipeMatcher matcher = new RecipeMatcher(pantry);
        int ready = 0;
        for (Recipe recipe : recipeRepository.getAll()) {
            if (matcher.match(recipe).canMakeNow()) {
                ready++;
            }
        }
        summary.setText(getString(R.string.home_summary, pantry.size(), ready));
    }
}

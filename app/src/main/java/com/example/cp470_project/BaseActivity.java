package com.example.cp470_project;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.cp470_project.pantry.PantryActivity;
import com.example.cp470_project.recipes.RecipeListActivity;
import com.example.cp470_project.scan.ScanActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Shared setup for every screen: edge-to-edge drawing, system-bar/keyboard insets, the toolbar and
 * its menu (Scan / Pantry / Recipes / Help).
 * Each layout must have a root view with id {@code main} and a MaterialToolbar with id {@code toolbar}.
 *
 * <p>Subclasses override {@link #getHelpTextRes()} and {@link #getVersionTextRes()} to describe
 * themselves in the Help dialog.
 */
public abstract class BaseActivity extends AppCompatActivity {

    @Nullable
    private AlertDialog helpDialog;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
    }

    @Override
    protected void onDestroy() {
        // Avoid leaking the Help dialog's window when the activity is destroyed (e.g. rotation).
        if (helpDialog != null) {
            helpDialog.dismiss();
            helpDialog = null;
        }
        super.onDestroy();
    }

    /** Call after setContentView(). */
    protected void setUpToolbar(CharSequence title, boolean showUp) {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(title);
            actionBar.setDisplayHomeAsUpEnabled(showUp);
        }

        View root = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    // ---- Help dialog content (override per screen) ----

    /** How to use this screen, shown in the Help dialog. */
    @StringRes
    protected int getHelpTextRes() {
        return R.string.help_default;
    }

    /** This screen's version, e.g. "Version 1.0", shown in the Help dialog. */
    @StringRes
    protected int getVersionTextRes() {
        return R.string.version_default;
    }

    // ---- Toolbar menu ----

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        // Hide the shortcut to the screen we're already on, and all of them before sign-in.
        boolean shortcuts = showsAppShortcuts();
        menu.findItem(R.id.menu_scan).setVisible(shortcuts && !(this instanceof ScanActivity));
        menu.findItem(R.id.menu_pantry).setVisible(shortcuts && !(this instanceof PantryActivity));
        menu.findItem(R.id.menu_recipes).setVisible(shortcuts && !(this instanceof RecipeListActivity));
        return true;
    }

    /** Whether the toolbar shows the Scan / Pantry / Recipes shortcuts. Login screens return false. */
    protected boolean showsAppShortcuts() {
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        } else if (id == R.id.menu_scan) {
            startActivity(new Intent(this, ScanActivity.class));
            return true;
        } else if (id == R.id.menu_pantry) {
            startActivity(new Intent(this, PantryActivity.class));
            return true;
        } else if (id == R.id.menu_recipes) {
            startActivity(RecipeListActivity.newIntent(this, false));
            return true;
        } else if (id == R.id.menu_help) {
            showHelp();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    /** Authors, this screen's version and how to use it. */
    protected void showHelp() {
        String message = getString(R.string.help_message,
                getString(R.string.help_authors, getString(R.string.authors)),
                getString(getVersionTextRes()),
                getString(getHelpTextRes()));
        helpDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.help_title)
                .setIcon(R.drawable.ic_help)
                .setMessage(message)
                .setPositiveButton(R.string.help_ok, null)
                .show();
    }
}

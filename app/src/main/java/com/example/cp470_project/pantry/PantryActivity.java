package com.example.cp470_project.pantry;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;

import com.example.cp470_project.BaseActivity;
import com.example.cp470_project.R;
import com.example.cp470_project.data.PantryRepository;
import com.example.cp470_project.logic.Ingredients;
import com.example.cp470_project.model.PantryItem;
import com.example.cp470_project.recipes.RecipeListActivity;
import com.example.cp470_project.scan.ScanActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.lang.ref.WeakReference;
import java.util.List;

/**
 * Shows and edits the ingredients the user currently has. The list is read by
 * {@link LoadPantryTask} (an AsyncTask) while a progress bar shows; tapping an ingredient opens
 * {@link PantryItemActivity} with its details.
 */
public class PantryActivity extends BaseActivity implements PantryAdapter.Listener {

    private PantryRepository repository;
    private PantryAdapter adapter;
    private TextView emptyView;
    private View loadingView;
    private LoadPantryTask loadTask;
    private TextInputEditText input;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pantry);
        setUpToolbar(getString(R.string.pantry_title), true);

        repository = new PantryRepository(this);
        emptyView = findViewById(R.id.pantry_empty);
        loadingView = findViewById(R.id.pantry_loading);
        input = findViewById(R.id.pantry_input);

        ListView list = findViewById(R.id.pantry_list);
        adapter = new PantryAdapter(this);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) ->
                startActivity(PantryItemActivity.newIntent(this, id)));

        findViewById(R.id.btn_pantry_add).setOnClickListener(v -> addFromInput());
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                addFromInput();
                return true;
            }
            return false;
        });
        findViewById(R.id.btn_pantry_clear).setOnClickListener(v -> confirmClear());
        findViewById(R.id.btn_pantry_scan).setOnClickListener(v ->
                startActivity(new Intent(this, ScanActivity.class)));
        findViewById(R.id.btn_pantry_recipes).setOnClickListener(v ->
                startActivity(RecipeListActivity.newIntent(this, false)));
    }

    @Override
    protected int getHelpTextRes() {
        return R.string.help_pantry;
    }

    @Override
    protected int getVersionTextRes() {
        return R.string.version_pantry;
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    protected void onDestroy() {
        if (loadTask != null) {
            loadTask.cancel(true);
            loadTask = null;
        }
        super.onDestroy();
    }

    /** Starts reading the pantry in the background (see LoadPantryTask). */
    private void refresh() {
        if (loadTask != null) {
            loadTask.cancel(true);
        }
        loadTask = new LoadPantryTask(this);
        loadTask.execute();
    }

    private void showLoading(boolean loading) {
        loadingView.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (loading && adapter.getCount() == 0) {
            emptyView.setVisibility(View.GONE); // don't flash "empty" before the items arrive
        }
    }

    /** Called on the main thread when LoadPantryTask has finished. */
    private void onPantryLoaded(List<PantryItem> items) {
        loadTask = null;
        showLoading(false);
        adapter.submit(items);
        emptyView.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setSubtitle(getString(R.string.pantry_count, items.size()));
        }
    }

    private void addFromInput() {
        CharSequence text = input.getText();
        List<String> items = Ingredients.parseList(text == null ? "" : text.toString());
        if (items.isEmpty()) {
            return;
        }
        int added = repository.addAll(items);
        input.setText(null);
        refresh();
        Toast.makeText(this, added == 0
                        ? getString(R.string.pantry_already_there)
                        : getResources().getQuantityString(R.plurals.pantry_added, added, added),
                Toast.LENGTH_SHORT).show();
    }

    private void confirmClear() {
        new MaterialAlertDialogBuilder(this)
                .setMessage(R.string.pantry_clear_confirm)
                .setPositiveButton(R.string.pantry_clear, (d, w) -> {
                    repository.clear();
                    refresh();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    @Override
    public void onRemove(PantryItem item) {
        repository.delete(item.getId());
        refresh();
        Snackbar.make(findViewById(R.id.main),
                        getString(R.string.pantry_removed, Ingredients.display(item.getName())),
                        Snackbar.LENGTH_LONG)
                .setAction(R.string.undo, v -> {
                    repository.add(item.getName());
                    refresh();
                })
                .show();
    }

    /**
     * Reads the pantry on a background thread, then shows it on the main thread.
     * Static with a WeakReference so it can't leak the activity if the user leaves while it runs.
     * (AsyncTask is deprecated in newer Android versions but is required by the course.)
     */
    @SuppressWarnings("deprecation")
    private static class LoadPantryTask extends AsyncTask<Void, Void, List<PantryItem>> {

        private final WeakReference<PantryActivity> activityRef;
        private final PantryRepository repository;

        LoadPantryTask(PantryActivity activity) {
            activityRef = new WeakReference<>(activity);
            repository = activity.repository;
        }

        @Override
        protected void onPreExecute() {
            PantryActivity activity = activityRef.get();
            if (activity != null) {
                activity.showLoading(true);
            }
        }

        @Override
        protected List<PantryItem> doInBackground(Void... unused) {
            return repository.getAll();
        }

        @Override
        protected void onPostExecute(List<PantryItem> items) {
            PantryActivity activity = activityRef.get();
            if (activity != null && !activity.isFinishing() && !activity.isDestroyed()) {
                activity.onPantryLoaded(items);
            }
        }
    }
}

package com.example.cp470_project.pantry;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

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

import java.util.List;

/** Shows and edits the ingredients the user currently has. */
public class PantryActivity extends BaseActivity implements PantryAdapter.Listener {

    private PantryRepository repository;
    private PantryAdapter adapter;
    private TextView emptyView;
    private TextInputEditText input;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pantry);
        setUpToolbar(getString(R.string.pantry_title), true);

        repository = new PantryRepository(this);
        emptyView = findViewById(R.id.pantry_empty);
        input = findViewById(R.id.pantry_input);

        RecyclerView list = findViewById(R.id.pantry_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        adapter = new PantryAdapter(this);
        list.setAdapter(adapter);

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

    private void refresh() {
        List<PantryItem> items = repository.getAll();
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
        repository.addAll(items);
        input.setText(null);
        refresh();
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
}

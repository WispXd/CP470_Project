package com.example.cp470_project.scan;

import android.content.ActivityNotFoundException;
import android.graphics.Bitmap;
import android.content.Intent;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;

import com.example.cp470_project.BaseActivity;
import com.example.cp470_project.R;
import com.example.cp470_project.data.PantryRepository;
import com.example.cp470_project.data.RecipeRepository;
import com.example.cp470_project.data.ScanHistoryRepository;
import com.example.cp470_project.logic.Ingredients;
import com.example.cp470_project.recipes.RecipeListActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lets the user photograph their fridge (or pick a photo), runs on-device ingredient detection and
 * adds the confirmed ingredients to the pantry. Uses the system camera app via TakePicture, so the
 * app needs no CAMERA permission. Suggestion: move to CameraX for a live, in-app scanning preview.
 *
 * <p>Every analysed photo is saved to the scan history by {@link SaveScanTask} (an AsyncTask);
 * the History button opens {@link ScanHistoryActivity}.
 */
public class ScanActivity extends BaseActivity {

    private static final String STATE_PHOTO_URI = "photo_uri";
    private static final String STATE_SCAN_ID = "scan_id";
    private static final int MAX_IMAGE_DIMENSION = 1280;

    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    private PantryRepository pantryRepository;
    private ScanHistoryRepository historyRepository;
    /** History row of the scan on screen, or -1 if none has been saved yet. */
    private long currentScanId = -1;
    /** Ingredients added before SaveScanTask finished; recorded once it has an id. */
    private final List<String> pendingAdded = new ArrayList<>();
    private SaveScanTask saveTask;
    private IngredientDetector detector;
    private Uri pendingPhotoUri;

    private ImageView preview;
    private LinearProgressIndicator progress;
    private TextView resultsLabel;
    private ChipGroup chipGroup;
    private TextView emptyText;
    private MaterialButton addSelectedButton;
    private TextInputEditText manualInput;

    private final ActivityResultLauncher<Uri> takePicture = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), saved -> {
                if (Boolean.TRUE.equals(saved) && pendingPhotoUri != null) {
                    analyse(pendingPhotoUri);
                }
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> pickImage = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    analyse(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan);
        setUpToolbar(getString(R.string.scan_title), true);

        if (savedInstanceState != null) {
            String saved = savedInstanceState.getString(STATE_PHOTO_URI);
            pendingPhotoUri = saved != null ? Uri.parse(saved) : null;
            currentScanId = savedInstanceState.getLong(STATE_SCAN_ID, -1);
        }

        pantryRepository = new PantryRepository(this);
        historyRepository = new ScanHistoryRepository(this);
        detector = new IngredientDetector(new RecipeRepository(this).getAllIngredientNames());

        preview = findViewById(R.id.scan_preview);
        progress = findViewById(R.id.scan_progress);
        resultsLabel = findViewById(R.id.scan_results_label);
        chipGroup = findViewById(R.id.scan_chips);
        emptyText = findViewById(R.id.scan_empty);
        addSelectedButton = findViewById(R.id.btn_add_selected);
        manualInput = findViewById(R.id.manual_input);

        findViewById(R.id.btn_take_photo).setOnClickListener(v -> launchCamera());
        findViewById(R.id.btn_choose_photo).setOnClickListener(v -> pickImage.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        addSelectedButton.setOnClickListener(v -> addSelected());
        findViewById(R.id.btn_scan_history).setOnClickListener(v ->
                startActivity(new Intent(this, ScanHistoryActivity.class)));
        findViewById(R.id.btn_manual_add).setOnClickListener(v -> addManual());
        manualInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                addManual();
                return true;
            }
            return false;
        });
    }

    @Override
    protected int getHelpTextRes() {
        return R.string.help_scan;
    }

    @Override
    protected int getVersionTextRes() {
        return R.string.version_scan;
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (pendingPhotoUri != null) {
            outState.putString(STATE_PHOTO_URI, pendingPhotoUri.toString());
        }
        outState.putLong(STATE_SCAN_ID, currentScanId);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (saveTask != null) {
            // Don't cancel: the scan should still be saved. The task only holds a WeakReference.
            saveTask = null;
        }
        detector.close();
        ioExecutor.shutdown();
    }

    private void launchCamera() {
        try {
            File dir = new File(getCacheDir(), "photos");
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
            File photo = new File(dir, "scan_" + System.currentTimeMillis() + ".jpg");
            pendingPhotoUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photo);
            takePicture.launch(pendingPhotoUri);
        } catch (ActivityNotFoundException | IllegalArgumentException e) {
            Toast.makeText(this, R.string.scan_no_camera, Toast.LENGTH_SHORT).show();
        }
    }

    private void analyse(Uri uri) {
        showLoading(true);
        ioExecutor.execute(() -> {
            try {
                Bitmap bitmap = ImageUtils.decodeSampledBitmap(this, uri, MAX_IMAGE_DIMENSION);
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    preview.setImageBitmap(bitmap);
                    preview.setVisibility(View.VISIBLE);
                    detector.detect(bitmap, new IngredientDetector.Callback() {
                        @Override
                        public void onResult(List<IngredientDetector.Candidate> candidates) {
                            if (isDestroyed()) return;
                            showLoading(false);
                            showCandidates(candidates);
                            saveToHistory(candidates);
                        }

                        @Override
                        public void onError(Exception e) {
                            if (isDestroyed()) return;
                            showLoading(false);
                            showError(e);
                        }
                    });
                });
            } catch (IOException | SecurityException e) {
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    showLoading(false);
                    showError(e);
                });
            }
        });
    }

    private void showLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showError(Exception e) {
        Toast.makeText(this, getString(R.string.scan_error, e.getMessage()), Toast.LENGTH_LONG).show();
    }

    private void showCandidates(List<IngredientDetector.Candidate> candidates) {
        chipGroup.removeAllViews();
        resultsLabel.setVisibility(View.VISIBLE);
        boolean none = candidates.isEmpty();
        emptyText.setVisibility(none ? View.VISIBLE : View.GONE);
        addSelectedButton.setVisibility(none ? View.GONE : View.VISIBLE);

        LayoutInflater inflater = getLayoutInflater();
        for (IngredientDetector.Candidate c : candidates) {
            Chip chip = (Chip) inflater.inflate(R.layout.item_chip_filter, chipGroup, false);
            chip.setText(getString(R.string.scan_candidate,
                    Ingredients.display(c.getName()), Math.round(c.getConfidence() * 100)));
            chip.setTag(c.getName());
            chip.setChecked(c.isKnownIngredient());
            chipGroup.addView(chip);
        }
    }

    private void addSelected() {
        List<String> selected = new ArrayList<>();
        for (int i = 0; i < chipGroup.getChildCount(); i++) {
            View child = chipGroup.getChildAt(i);
            if (child instanceof Chip && ((Chip) child).isChecked()) {
                selected.add((String) child.getTag());
            }
        }
        if (selected.isEmpty()) {
            Toast.makeText(this, R.string.scan_nothing_selected, Toast.LENGTH_SHORT).show();
            return;
        }
        showAdded(pantryRepository.addAll(selected));
        recordAdded(selected);
    }

    /** Starts a new history entry for the scan just shown. */
    private void saveToHistory(List<IngredientDetector.Candidate> candidates) {
        List<String> names = new ArrayList<>();
        for (IngredientDetector.Candidate c : candidates) {
            names.add(c.getName());
        }
        currentScanId = -1;
        pendingAdded.clear();
        saveTask = new SaveScanTask(this, historyRepository, names);
        saveTask.execute();
    }

    private void recordAdded(List<String> names) {
        if (currentScanId > 0) {
            historyRepository.markAdded(currentScanId, names);
        } else if (saveTask != null) {
            pendingAdded.addAll(names); // the scan isn't saved yet: record when it is
        }
    }

    /** Called on the main thread once SaveScanTask has stored the scan. */
    private void onScanSaved(long scanId) {
        saveTask = null;
        currentScanId = scanId;
        if (!pendingAdded.isEmpty()) {
            historyRepository.markAdded(scanId, pendingAdded);
            pendingAdded.clear();
        }
    }

    private void addManual() {
        CharSequence text = manualInput.getText();
        List<String> items = Ingredients.parseList(text == null ? "" : text.toString());
        if (items.isEmpty()) {
            return;
        }
        manualInput.setText(null);
        showAdded(pantryRepository.addAll(items));
    }

    private void showAdded(int count) {
        Snackbar.make(findViewById(R.id.main), getString(R.string.scan_added, count), Snackbar.LENGTH_LONG)
                .setAction(R.string.see_recipes, v -> startActivity(RecipeListActivity.newIntent(this, false)))
                .show();
    }

    /**
     * Saves a scan to the history on a background thread, so the screen never waits for the
     * database. Static with a WeakReference so it can't leak the activity; the scan is saved even
     * if the user leaves first. (AsyncTask is deprecated in newer Android versions but is required
     * by the course.)
     */
    @SuppressWarnings("deprecation")
    private static class SaveScanTask extends AsyncTask<Void, Void, Long> {

        private final WeakReference<ScanActivity> activityRef;
        private final ScanHistoryRepository repository;
        private final List<String> detected;
        private final long createdAt = System.currentTimeMillis();

        SaveScanTask(ScanActivity activity, ScanHistoryRepository repository, List<String> detected) {
            activityRef = new WeakReference<>(activity);
            this.repository = repository;
            this.detected = detected;
        }

        @Override
        protected Long doInBackground(Void... unused) {
            return repository.insert(detected, createdAt);
        }

        @Override
        protected void onPostExecute(Long scanId) {
            ScanActivity activity = activityRef.get();
            if (activity != null && !activity.isDestroyed()) {
                activity.onScanSaved(scanId);
            }
        }
    }
}

package com.example.cp470_project.cooking;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.SystemClock;
import android.speech.RecognizerIntent;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.WindowManager;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;

import com.example.cp470_project.BaseActivity;
import com.example.cp470_project.R;
import com.example.cp470_project.data.RecipeRepository;
import com.example.cp470_project.logic.StepTimerParser;
import com.example.cp470_project.logic.VoiceCommandParser;
import com.example.cp470_project.model.Recipe;
import com.example.cp470_project.recipes.ReviewDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.List;
import java.util.Locale;

/**
 * Hands-free, step-by-step cooking:
 * - each step is read aloud (TextToSpeech);
 * - swipe left/right to move between steps (GestureDetector, from the swipe sample);
 * - pinch to resize the step text (ScaleGestureDetector, from the pinch sample);
 * - voice commands "next / back / repeat / start timer / stop";
 * - a countdown timer when a step mentions a duration ("simmer for 20 minutes").
 * The screen stays on while this Activity is visible.
 */
public class CookingModeActivity extends BaseActivity implements SwipeGestureListener.OnSwipeListener {

    private static final String EXTRA_RECIPE_ID = "recipe_id";
    private static final String STATE_STEP = "step";
    private static final String STATE_TEXT_SIZE = "text_size";
    private static final String STATE_MUTED = "muted";
    private static final String STATE_TIMER_END = "timer_end";

    public static Intent newIntent(Context context, long recipeId) {
        return new Intent(context, CookingModeActivity.class).putExtra(EXTRA_RECIPE_ID, recipeId);
    }

    private Recipe recipe;
    private int stepIndex;
    private CookingVoiceGuide voiceGuide;
    private GestureDetector swipeDetector;
    private ScaleGestureDetector scaleDetector;
    private boolean zoomedThisGesture;

    private CountDownTimer timer;
    private long timerEndElapsed; // SystemClock.elapsedRealtime() when the timer ends, 0 if none

    private TextView stepCounter;
    private LinearProgressIndicator progress;
    private ScrollView stepScroll;
    private TextView stepText;
    private MaterialButton prevButton;
    private MaterialButton nextButton;
    private MaterialButton timerButton;
    private MaterialButton muteButton;

    private final ActivityResultLauncher<Intent> speechLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    handleVoice(result.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS));
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cooking_mode);

        recipe = new RecipeRepository(this).getById(getIntent().getLongExtra(EXTRA_RECIPE_ID, -1));
        if (recipe == null || recipe.getSteps().isEmpty()) {
            Toast.makeText(this, R.string.detail_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        setUpToolbar(recipe.getName(), true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // Leave cooking mode once the end-of-recipe review is saved or skipped (survives rotation).
        ReviewDialog.setOnClosedListener(this, this::finish);

        stepCounter = findViewById(R.id.cooking_step_counter);
        progress = findViewById(R.id.cooking_progress);
        stepScroll = findViewById(R.id.cooking_step_scroll);
        stepText = findViewById(R.id.cooking_step_text);
        prevButton = findViewById(R.id.btn_prev);
        nextButton = findViewById(R.id.btn_next);
        timerButton = findViewById(R.id.btn_timer);
        muteButton = findViewById(R.id.btn_mute);

        voiceGuide = new CookingVoiceGuide(this);

        if (savedInstanceState != null) {
            stepIndex = Math.min(savedInstanceState.getInt(STATE_STEP), recipe.getSteps().size() - 1);
            float size = savedInstanceState.getFloat(STATE_TEXT_SIZE, 0f);
            if (size > 0) {
                stepText.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
            }
            voiceGuide.setMuted(savedInstanceState.getBoolean(STATE_MUTED));
            timerEndElapsed = savedInstanceState.getLong(STATE_TIMER_END);
        }

        swipeDetector = new GestureDetector(this, new SwipeGestureListener(this, this));
        scaleDetector = new ScaleGestureDetector(this,
                new PinchTextZoomListener(stepText, 16f, 64f, () -> zoomedThisGesture = true));
        stepScroll.setOnTouchListener(this::onStepTouch);

        prevButton.setOnClickListener(v -> previousStep());
        nextButton.setOnClickListener(v -> nextStep());
        findViewById(R.id.btn_repeat).setOnClickListener(v -> speakCurrentStep());
        timerButton.setOnClickListener(v -> toggleTimer());
        findViewById(R.id.btn_voice).setOnClickListener(v -> listenForCommand());
        muteButton.setOnClickListener(v -> {
            voiceGuide.setMuted(!voiceGuide.isMuted());
            updateMuteButton();
        });
        updateMuteButton();

        long remaining = timerEndElapsed - SystemClock.elapsedRealtime();
        if (timerEndElapsed > 0 && remaining > 0) {
            startTimer(remaining);
        } else {
            timerEndElapsed = 0;
        }

        // Only read the step aloud on first launch, not after rotation.
        showStep(stepIndex, savedInstanceState == null);
    }

    @Override
    protected int getHelpTextRes() {
        return R.string.help_cooking;
    }

    @Override
    protected int getVersionTextRes() {
        return R.string.version_cooking;
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_STEP, stepIndex);
        outState.putFloat(STATE_TEXT_SIZE, stepText.getTextSize());
        outState.putBoolean(STATE_MUTED, voiceGuide.isMuted());
        outState.putLong(STATE_TIMER_END, timerEndElapsed);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (voiceGuide != null) {
            voiceGuide.stop();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) {
            timer.cancel();
        }
        if (voiceGuide != null) {
            voiceGuide.shutdown();
        }
    }

    // ---- Gestures ----

    @SuppressLint("ClickableViewAccessibility")
    private boolean onStepTouch(View v, MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            zoomedThisGesture = false;
        }
        scaleDetector.onTouchEvent(event);
        swipeDetector.onTouchEvent(event);
        // Returning false lets the ScrollView keep scrolling long steps vertically.
        return scaleDetector.isInProgress();
    }

    @Override
    public void onSwipeLeft() {
        if (!zoomedThisGesture) nextStep();
    }

    @Override
    public void onSwipeRight() {
        if (!zoomedThisGesture) previousStep();
    }

    // ---- Steps ----

    private String currentStep() {
        return recipe.getSteps().get(stepIndex);
    }

    private void showStep(int index, boolean speak) {
        List<String> steps = recipe.getSteps();
        stepIndex = index;
        stepCounter.setText(getString(R.string.cooking_step_counter, index + 1, steps.size()));
        progress.setMax(steps.size());
        progress.setProgress(index + 1);
        stepText.setText(steps.get(index));
        stepScroll.scrollTo(0, 0);
        prevButton.setEnabled(index > 0);
        nextButton.setText(index == steps.size() - 1 ? R.string.cooking_finish : R.string.cooking_next);
        updateTimerButton();
        if (speak) {
            speakCurrentStep();
        }
    }

    private void speakCurrentStep() {
        voiceGuide.speak(getString(R.string.cooking_step_speech, stepIndex + 1, currentStep()));
    }

    private void nextStep() {
        if (stepIndex >= recipe.getSteps().size() - 1) {
            finishCooking();
        } else {
            showStep(stepIndex + 1, true);
        }
    }

    private void previousStep() {
        if (stepIndex > 0) {
            showStep(stepIndex - 1, true);
        }
    }

    private void finishCooking() {
        voiceGuide.speak(getString(R.string.cooking_done_speech));
        ReviewDialog.show(getSupportFragmentManager(), recipe.getId());
    }

    // ---- Timer ----

    private void toggleTimer() {
        if (timer != null) {
            timer.cancel();
            timer = null;
            timerEndElapsed = 0;
            updateTimerButton();
            return;
        }
        int minutes = StepTimerParser.parseMinutes(currentStep());
        if (minutes > 0) {
            startTimer(minutes * 60_000L);
        } else {
            Toast.makeText(this, R.string.cooking_no_timer, Toast.LENGTH_SHORT).show();
        }
    }

    private void startTimer(long durationMs) {
        timerEndElapsed = SystemClock.elapsedRealtime() + durationMs;
        timer = new CountDownTimer(durationMs, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                updateTimerButton();
            }

            @Override
            public void onFinish() {
                timer = null;
                timerEndElapsed = 0;
                updateTimerButton();
                voiceGuide.speak(getString(R.string.cooking_timer_done));
                Toast.makeText(CookingModeActivity.this, R.string.cooking_timer_done, Toast.LENGTH_LONG).show();
            }
        }.start();
        updateTimerButton();
    }

    /** The timer keeps running if the user moves to another step (e.g. pasta boils while making sauce). */
    private void updateTimerButton() {
        if (timer != null) {
            long seconds = Math.max(0, (timerEndElapsed - SystemClock.elapsedRealtime()) / 1000);
            String left = String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60);
            timerButton.setText(getString(R.string.cooking_timer_running, left));
            timerButton.setVisibility(View.VISIBLE);
            return;
        }
        int minutes = StepTimerParser.parseMinutes(currentStep());
        if (minutes > 0) {
            timerButton.setText(getString(R.string.cooking_timer_start, minutes));
            timerButton.setVisibility(View.VISIBLE);
        } else {
            timerButton.setVisibility(View.GONE);
        }
    }

    // ---- Voice ----

    private void updateMuteButton() {
        muteButton.setText(voiceGuide.isMuted() ? R.string.cooking_unmute : R.string.cooking_mute);
    }

    /**
     * Uses the system speech recogniser (no RECORD_AUDIO permission needed).
     */
    private void listenForCommand() {
        voiceGuide.stop();
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.cooking_voice_prompt))
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        try {
            speechLauncher.launch(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.cooking_voice_unavailable, Toast.LENGTH_LONG).show();
        }
    }

    private void handleVoice(List<String> heard) {
        switch (VoiceCommandParser.parse(heard)) {
            case NEXT:
                nextStep();
                break;
            case PREVIOUS:
                previousStep();
                break;
            case REPEAT:
                speakCurrentStep();
                break;
            case START_TIMER:
                if (timer == null) toggleTimer();
                break;
            case STOP:
                voiceGuide.stop();
                break;
            default:
                String said = heard == null || heard.isEmpty() ? "" : heard.get(0);
                Toast.makeText(this, getString(R.string.cooking_voice_unknown, said), Toast.LENGTH_SHORT).show();
        }
    }
}

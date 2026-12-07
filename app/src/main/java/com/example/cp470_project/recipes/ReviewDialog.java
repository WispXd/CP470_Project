package com.example.cp470_project.recipes;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;

import com.example.cp470_project.R;
import com.example.cp470_project.data.RecipeRepository;
import com.example.cp470_project.model.Review;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * "How was it?" dialog, shown from the recipe screen and at the end of cooking mode.
 *
 * <p>It is a {@link DialogFragment}, so the FragmentManager re-creates it after rotation (the typed
 * comment and star rating are restored automatically because the views have ids). A lambda can't
 * survive rotation, so "closed" is reported with the Fragment Result API instead: the activity calls
 * {@link #setOnClosedListener} in onCreate(), which re-registers the listener every time.
 */
public class ReviewDialog extends DialogFragment {

    public static final String TAG = "review_dialog";
    private static final String REQUEST_KEY = "review_dialog_closed";
    private static final String ARG_RECIPE_ID = "recipe_id";

    /** Shows the dialog unless it is already showing (e.g. after a double tap). */
    public static void show(@NonNull FragmentManager fragmentManager, long recipeId) {
        if (fragmentManager.findFragmentByTag(TAG) != null) {
            return;
        }
        ReviewDialog dialog = new ReviewDialog();
        Bundle args = new Bundle();
        args.putLong(ARG_RECIPE_ID, recipeId);
        dialog.setArguments(args);
        dialog.show(fragmentManager, TAG);
    }

    /**
     * Runs {@code onClosed} after the dialog closes, whether the review was saved or skipped.
     * Call from the activity's onCreate().
     */
    public static void setOnClosedListener(@NonNull FragmentActivity activity, @NonNull Runnable onClosed) {
        activity.getSupportFragmentManager().setFragmentResultListener(
                REQUEST_KEY, activity, (requestKey, result) -> onClosed.run());
    }

    /**
     * Same as {@link #setOnClosedListener(FragmentActivity, Runnable)}, for a fragment that showed the
     * dialog with {@code show(getParentFragmentManager(), id)}. Call from the fragment's onCreate().
     */
    public static void setOnClosedListener(@NonNull Fragment fragment, @NonNull Runnable onClosed) {
        fragment.getParentFragmentManager().setFragmentResultListener(
                REQUEST_KEY, fragment, (requestKey, result) -> onClosed.run());
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Context context = requireContext();
        long recipeId = requireArguments().getLong(ARG_RECIPE_ID);

        View view = LayoutInflater.from(context).inflate(R.layout.dialog_review, null, false);
        RatingBar ratingBar = view.findViewById(R.id.review_rating);
        EditText comment = view.findViewById(R.id.review_comment);

        return new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.review_title)
                .setView(view)
                .setPositiveButton(R.string.review_save, (d, w) -> {
                    int rating = Math.max(1, Math.round(ratingBar.getRating()));
                    String text = comment.getText() == null ? "" : comment.getText().toString().trim();
                    new RecipeRepository(context).addReview(
                            new Review(0, recipeId, rating, text, System.currentTimeMillis()));
                    Toast.makeText(context, R.string.review_saved, Toast.LENGTH_SHORT).show();
                    notifyClosed();
                })
                .setNegativeButton(R.string.review_skip, (d, w) -> notifyClosed())
                .create();
    }

    /** Back button or tap outside. */
    @Override
    public void onCancel(@NonNull DialogInterface dialog) {
        super.onCancel(dialog);
        notifyClosed();
    }

    // Note: we deliberately don't use onDismiss(), because DialogFragment also calls it while the
    // dialog is torn down for rotation, which would wrongly report "closed" (and finish cooking mode).
    private void notifyClosed() {
        getParentFragmentManager().setFragmentResult(REQUEST_KEY, Bundle.EMPTY);
    }
}

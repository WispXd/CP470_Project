package com.example.cp470_project.recipes;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.example.cp470_project.R;
import com.example.cp470_project.data.RecipeRepository;
import com.example.cp470_project.model.Review;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** "How was it?" dialog, shown from the recipe screen and at the end of cooking mode. */
public final class ReviewDialog {

    private ReviewDialog() {
    }

    /** @param onClosed runs after the dialog closes, whether the review was saved or skipped. */
    public static void show(Activity activity, long recipeId, @Nullable Runnable onClosed) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_review, null, false);
        RatingBar ratingBar = view.findViewById(R.id.review_rating);
        EditText comment = view.findViewById(R.id.review_comment);

        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.review_title)
                .setView(view)
                .setPositiveButton(R.string.review_save, (d, w) -> {
                    int rating = Math.max(1, Math.round(ratingBar.getRating()));
                    String text = comment.getText() == null ? "" : comment.getText().toString().trim();
                    new RecipeRepository(activity).addReview(
                            new Review(0, recipeId, rating, text, System.currentTimeMillis()));
                    Toast.makeText(activity, R.string.review_saved, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.review_skip, null)
                .setOnDismissListener(d -> {
                    if (onClosed != null) {
                        onClosed.run();
                    }
                })
                .show();
    }
}

package com.example.cp470_project.scan;

import android.graphics.Bitmap;

import com.example.cp470_project.logic.Ingredients;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Wraps ML Kit's on-device image labeller and turns its labels into ingredient suggestions.
 *
 * The default model recognises ~400 general categories (e.g. "Banana", "Bread", "Vegetable"), so
 * results are suggestions the user confirms. For better fridge accuracy, swap in a custom
 * food-trained TFLite model (ML Kit custom labelling) or a multimodal cloud model later.
 */
public class IngredientDetector {

    public interface Callback {
        void onResult(List<Candidate> candidates);

        void onError(Exception e);
    }

    /** A possible ingredient found in the photo. */
    public static class Candidate {
        private final String name;
        private final float confidence;
        private final boolean knownIngredient;

        Candidate(String name, float confidence, boolean knownIngredient) {
            this.name = name;
            this.confidence = confidence;
            this.knownIngredient = knownIngredient;
        }

        public String getName() { return name; }
        public float getConfidence() { return confidence; }
        /** True if some recipe in the database uses this ingredient. */
        public boolean isKnownIngredient() { return knownIngredient; }
    }

    /** Generic labels that describe the scene rather than an ingredient. */
    private static final Set<String> NON_INGREDIENTS = new HashSet<>();

    static {
        for (String s : Arrays.asList("food", "fruit", "vegetable", "produce", "dish", "cuisine",
                "recipe", "ingredient", "tableware", "plant", "flower", "natural foods", "staple food",
                "superfood", "whole food", "local food", "vegan nutrition", "vegetarian food",
                "refrigerator", "home appliance", "major appliance", "kitchen appliance", "kitchen",
                "shelf", "shelving", "container", "bottle", "plastic", "glass", "jar", "drink",
                "close-up", "still life", "table", "room", "indoor", "snack", "meal", "lunch",
                "breakfast", "dinner", "baked goods", "fast food", "junk food", "comfort food",
                "finger food", "cookware and bakeware", "food storage containers", "bowl", "plate",
                "cup", "box", "packaging", "product", "metal", "paper", "event", "fun", "pattern")) {
            NON_INGREDIENTS.add(Ingredients.normalize(s));
        }
    }

    private final ImageLabeler labeler;
    private final Set<String> knownIngredients = new HashSet<>();

    public IngredientDetector(Collection<String> recipeIngredients) {
        labeler = ImageLabeling.getClient(new ImageLabelerOptions.Builder()
                .setConfidenceThreshold(0.5f)
                .build());
        for (String name : recipeIngredients) {
            knownIngredients.add(Ingredients.normalize(name));
        }
    }

    /** Results are delivered on the main thread. */
    public void detect(Bitmap bitmap, Callback callback) {
        labeler.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener(labels -> callback.onResult(toCandidates(labels)))
                .addOnFailureListener(callback::onError);
    }

    private List<Candidate> toCandidates(List<ImageLabel> labels) {
        List<Candidate> out = new ArrayList<>();
        for (ImageLabel label : labels) {
            String name = Ingredients.normalize(label.getText());
            if (name.isEmpty() || NON_INGREDIENTS.contains(name)) {
                continue;
            }
            out.add(new Candidate(name, label.getConfidence(), isKnown(name)));
        }
        // Known ingredients first, then by confidence.
        Collections.sort(out, (a, b) -> {
            if (a.knownIngredient != b.knownIngredient) {
                return a.knownIngredient ? -1 : 1;
            }
            return Float.compare(b.confidence, a.confidence);
        });
        return out;
    }

    private boolean isKnown(String name) {
        if (knownIngredients.contains(name)) {
            return true;
        }
        for (String known : knownIngredients) {
            if (Ingredients.containsWord(known, name)) {
                return true;
            }
        }
        return false;
    }

    public void close() {
        labeler.close();
    }
}

package com.example.cp470_project.scan;

import android.graphics.Bitmap;

import com.example.cp470_project.logic.Ingredients;
import com.example.cp470_project.logic.LabelTextMatcher;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Turns a fridge photo into ingredient suggestions with two on-device ML Kit models, run together:
 *
 * <ul>
 *   <li>The image labeller recognises about 400 general categories ("Banana", "Bread"). It finds
 *   loose fruit and vegetables but can't tell what is inside a carton or tub.</li>
 *   <li>The text recognizer reads the packaging ("HALF &amp; HALF CREAM", "Yogourt"), and
 *   {@link LabelTextMatcher} turns those words into ingredients. This is what finds packaged food.</li>
 * </ul>
 *
 * Results are suggestions the user confirms. For better accuracy still, swap in a custom
 * food-trained model (ML Kit custom labelling) later.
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
    private final TextRecognizer textRecognizer;
    private final Set<String> knownIngredients = new HashSet<>();
    /** Names worth looking for in package text: recipe ingredients plus common groceries. */
    private final Set<String> vocabulary;

    public IngredientDetector(Collection<String> recipeIngredients) {
        labeler = ImageLabeling.getClient(new ImageLabelerOptions.Builder()
                .setConfidenceThreshold(0.5f)
                .build());
        textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        for (String name : recipeIngredients) {
            knownIngredients.add(Ingredients.normalize(name));
        }
        vocabulary = LabelTextMatcher.vocabulary(recipeIngredients);
    }

    /**
     * Runs the labeller and the text recognizer on the same photo and merges what they find.
     * Fails only if both fail. Results are delivered on the main thread.
     */
    public void detect(Bitmap bitmap, Callback callback) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        Task<List<ImageLabel>> labelTask = labeler.process(image);
        Task<Text> textTask = textRecognizer.process(image);
        Tasks.whenAllComplete(labelTask, textTask).addOnCompleteListener(done -> {
            if (!labelTask.isSuccessful() && !textTask.isSuccessful()) {
                Exception e = labelTask.getException() != null ? labelTask.getException() : textTask.getException();
                callback.onError(e != null ? e : new IllegalStateException("Image analysis failed"));
                return;
            }
            List<ImageLabel> labels = labelTask.isSuccessful()
                    ? labelTask.getResult() : Collections.<ImageLabel>emptyList();
            String text = textTask.isSuccessful() && textTask.getResult() != null
                    ? textTask.getResult().getText() : "";
            callback.onResult(toCandidates(labels, text));
        });
    }

    private List<Candidate> toCandidates(List<ImageLabel> labels, String packageText) {
        // One candidate per ingredient, keeping the highest confidence from either model.
        Map<String, Float> best = new LinkedHashMap<>();
        for (LabelTextMatcher.Match match : LabelTextMatcher.find(packageText, vocabulary)) {
            keepBest(best, match.getName(), match.getConfidence());
        }
        for (ImageLabel label : labels) {
            String name = Ingredients.normalize(label.getText());
            if (name.isEmpty() || NON_INGREDIENTS.contains(name)) {
                continue;
            }
            keepBest(best, name, label.getConfidence());
        }
        List<Candidate> out = new ArrayList<>();
        for (Map.Entry<String, Float> e : best.entrySet()) {
            out.add(new Candidate(e.getKey(), e.getValue(), isKnown(e.getKey())));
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

    private static void keepBest(Map<String, Float> best, String name, float confidence) {
        Float before = best.get(name);
        if (before == null || before < confidence) {
            best.put(name, confidence);
        }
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
        textRecognizer.close();
    }
}
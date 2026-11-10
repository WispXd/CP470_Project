package com.example.cp470_project.cooking;

import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.ScaleGestureDetector;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Pinch-to-resize text. Adapted from the course "PinchingApp" sample (MyImageScaling): instead of
 * scaling the view (which can push text off-screen) it changes the text size, clamped to a range,
 * and it holds a reference to its target instead of using a static field on the Activity (which
 * leaks the Activity).
 */
public class PinchTextZoomListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {

    private final TextView target;
    private final float minPx;
    private final float maxPx;
    @Nullable
    private final Runnable onZoom;

    public PinchTextZoomListener(TextView target, float minSp, float maxSp, @Nullable Runnable onZoom) {
        this.target = target;
        this.onZoom = onZoom;
        DisplayMetrics metrics = target.getResources().getDisplayMetrics();
        this.minPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, minSp, metrics);
        this.maxPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, maxSp, metrics);
    }

    @Override
    public boolean onScale(@NonNull ScaleGestureDetector detector) {
        float size = target.getTextSize() * detector.getScaleFactor();
        size = Math.max(minPx, Math.min(maxPx, size));
        target.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        if (onZoom != null) {
            onZoom.run();
        }
        return true;
    }
}

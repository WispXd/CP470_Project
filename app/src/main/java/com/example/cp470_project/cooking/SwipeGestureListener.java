package com.example.cp470_project.cooking;

import android.content.Context;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ViewConfiguration;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Detects horizontal swipes. Adapted from the course "swipeApp" sample (MyGestureListener), with two
 * changes: it reports swipes through a callback instead of hard-coding which Activity to start, and
 * thresholds are in dp so they feel the same on every screen density.
 */
public class SwipeGestureListener extends GestureDetector.SimpleOnGestureListener {

    public interface OnSwipeListener {
        void onSwipeLeft();

        void onSwipeRight();
    }

    private static final float MIN_DISTANCE_DP = 80f;

    private final OnSwipeListener listener;
    private final float minDistancePx;
    private final float minVelocityPx;

    public SwipeGestureListener(Context context, OnSwipeListener listener) {
        this.listener = listener;
        this.minDistancePx = MIN_DISTANCE_DP * context.getResources().getDisplayMetrics().density;
        this.minVelocityPx = ViewConfiguration.get(context).getScaledMinimumFlingVelocity() * 2f;
    }

    @Override
    public boolean onDown(@NonNull MotionEvent e) {
        return true;
    }

    @Override
    public boolean onFling(@Nullable MotionEvent start, @NonNull MotionEvent end, float velocityX, float velocityY) {
        if (start == null) {
            return false;
        }
        float dx = end.getX() - start.getX();
        float dy = end.getY() - start.getY();
        if (Math.abs(dx) <= Math.abs(dy)) {
            return false; // mostly vertical: let the ScrollView handle it
        }
        if (Math.abs(dx) < minDistancePx || Math.abs(velocityX) < minVelocityPx) {
            return false;
        }
        if (dx < 0) {
            listener.onSwipeLeft();
        } else {
            listener.onSwipeRight();
        }
        return true;
    }
}

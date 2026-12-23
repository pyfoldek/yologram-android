package org.telegram.ui.Components;

import android.animation.ValueAnimator;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;

import androidx.dynamicanimation.animation.FloatPropertyCompat;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NullgramConfig;
import org.telegram.messenger.R;

/**
 * Yologram's touch and state animations. Springs keep their speed when the target changes half-way, so a quick second
 * tap or a cancelled press never jumps. Everything stands still when the user or the system turned animations off.
 */
public class Springs {

    private static final FloatPropertyCompat<View> SCALE = new FloatPropertyCompat<View>("scale") {
        @Override
        public float getValue(View view) {
            return view.getScaleX();
        }

        @Override
        public void setValue(View view, float value) {
            view.setScaleX(value);
            view.setScaleY(value);
        }
    };

    public static boolean enabled() {
        return NullgramConfig.animations() && (Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled());
    }

    /** Sinks a view under the finger by about 5dp on each side, whatever its width, and lets it bounce back. */
    public static void press(View view, boolean pressed) {
        SpringAnimation a = (SpringAnimation) view.getTag(R.id.yologram_press_spring);
        if (!enabled()) {
            if (a != null) {
                a.cancel();
                SCALE.setValue(view, 1f);
            }
            return;
        }
        if (a == null) {
            if (!pressed) {
                return;
            }
            a = new SpringAnimation(view, SCALE, 1f);
            a.setMinimumVisibleChange(0.0005f);
            view.setTag(R.id.yologram_press_spring, a);
        }
        final float sunk = Math.max(0.90f, Math.min(0.98f, 1f - AndroidUtilities.dp(10) / (float) Math.max(1, view.getWidth())));
        a.getSpring().setStiffness(pressed ? 900f : 420f).setDampingRatio(pressed ? 1f : 0.5f);
        a.animateToFinalPosition(pressed ? sunk : 1f);
    }

    /** Brings a view in from slightly below; order delays the parts of one screen after each other. */
    public static void appear(View view, int order) {
        if (!enabled()) {
            return;
        }
        view.setAlpha(0f);
        view.setTranslationY(AndroidUtilities.dp(28));
        view.animate().alpha(1f).translationY(0f).setStartDelay(60 + 35L * order).setDuration(420).setInterpolator(new android.view.animation.OvershootInterpolator(1.1f)).start();
    }

    /** Press feedback for a view that handles its own clicks. */
    @SuppressWarnings("ClickableViewAccessibility")
    public static <T extends View> T pressable(T view) {
        view.setOnTouchListener((v, e) -> {
            final int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                press(v, true);
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                press(v, false);
            }
            return false;
        });
        return view;
    }

    /** A number that a view draws from: jumps with set(), springs with to(). */
    public static class Value extends FloatPropertyCompat<View> {
        private final View view;
        private final SpringAnimation animation;
        private float value;

        public Value(View view, float stiffness, float damping) {
            super("value");
            this.view = view;
            animation = new SpringAnimation(view, this);
            animation.setSpring(new SpringForce().setStiffness(stiffness).setDampingRatio(damping));
            animation.setMinimumVisibleChange(0.002f);
        }

        public float get() {
            return value;
        }

        public void set(float v) {
            animation.cancel();
            setValue(view, v);
        }

        public void to(float v) {
            if (!enabled() || !view.isAttachedToWindow()) {
                set(v);
            } else {
                animation.animateToFinalPosition(v);
            }
        }

        @Override
        public float getValue(View v) {
            return value;
        }

        @Override
        public void setValue(View v, float next) {
            value = next;
            view.invalidate();
        }
    }
}

package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.MaterialYou;
import org.telegram.ui.ActionBar.Theme;

import java.util.function.IntConsumer;

/** One choice out of a few: a track with labels and a pill that springs to the chosen one. */
public class SegmentedRow extends LinearLayout {

    private final TextView[] labels;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Springs.Value position = new Springs.Value(this, 520f, 0.78f);

    public SegmentedRow(Context context, String[] names, int selected, IntConsumer onSelect) {
        super(context);
        setOrientation(HORIZONTAL);
        setPadding(dp(16), dp(8), dp(16), dp(14));
        setWillNotDraw(false);
        labels = new TextView[names.length];
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            final TextView label = new TextView(context);
            label.setText(names[i]);
            label.setGravity(Gravity.CENTER);
            label.setTextSize(14);
            label.setSingleLine(true);
            label.setTypeface(AndroidUtilities.bold());
            label.setPadding(dp(6), dp(13), dp(6), dp(13));
            label.setOnClickListener(v -> {
                if (!v.isSelected()) {
                    select(index, true);
                    onSelect.accept(index);
                }
            });
            labels[i] = label;
            addView(label, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        }
        select(selected, false);
    }

    public void select(int index, boolean animated) {
        for (int i = 0; i < labels.length; i++) {
            labels[i].setSelected(i == index);
        }
        if (animated) {
            position.to(index);
        } else {
            position.set(index);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final float left = getPaddingLeft(), right = getWidth() - getPaddingRight();
        final float top = getPaddingTop(), bottom = getHeight() - getPaddingBottom();
        final float r = Math.min((bottom - top) / 2f, MaterialYou.isEnabled() ? MaterialYou.radius(22) : dp(12));
        paint.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
        rect.set(left, top, right, bottom);
        canvas.drawRoundRect(rect, r, r, paint);
        final float cell = (right - left) / labels.length;
        final float gap = dp(4);
        // the spring may overshoot: the pill leans into the edge instead of leaving the track
        final float x = Math.max(left + gap, Math.min(right - cell + gap, left + cell * position.get() + gap));
        paint.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        rect.set(x, top + gap, Math.min(right - gap, x + cell - 2 * gap), bottom - gap);
        final float inner = Math.max(0, r - gap);
        canvas.drawRoundRect(rect, inner, inner, paint);
        final int on = Theme.getColor(Theme.key_featuredStickers_buttonText), off = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        for (int i = 0; i < labels.length; i++) {
            final int color = ColorUtils.blendARGB(off, on, Math.max(0f, 1f - Math.abs(position.get() - i)));
            if (labels[i].getCurrentTextColor() != color) {
                labels[i].setTextColor(color);
            }
        }
    }
}

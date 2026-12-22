package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

import org.telegram.ui.ActionBar.MaterialYou;

/** One theme colour to pick. */
public class ColorSwatch extends View {
    private final int color;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final Springs.Value on = new Springs.Value(this, 480f, 0.6f);

    public ColorSwatch(Context context, int color) {
        super(context);
        this.color = color;
        fill.setColor(color);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        setContentDescription(MaterialYou.s("Color ", "Цвет ") + String.format("#%06X", color & 0xFFFFFF));
        Springs.pressable(this);
    }

    public void setSelectedColor(int seed, boolean animated) {
        final boolean selected = (seed | 0xFF000000) == (color | 0xFF000000);
        setSelected(selected);
        if (animated) {
            on.to(selected ? 1f : 0f);
        } else {
            on.set(selected ? 1f : 0f);
        }
    }

    /** A circle; the chosen one becomes a rounded square inside a ring, with the tick growing in. */
    @Override
    protected void onDraw(Canvas canvas) {
        final float t = on.get(), shown = Math.max(0f, Math.min(1f, t));
        final float cx = getWidth() / 2f, cy = getHeight() / 2f;
        final float full = Math.min(getWidth(), getHeight()) / 2f - dp(2);
        final float r = full - dp(4) * t;
        rect.set(cx - r, cy - r, cx + r, cy + r);
        final float corner = r * (1f - 0.42f * shown);
        canvas.drawRoundRect(rect, corner, corner, fill);
        if (shown <= 0.01f) {
            return;
        }
        stroke.setColor(color);
        stroke.setAlpha((int) (255 * shown));
        stroke.setStrokeWidth(dp(2));
        rect.set(cx - full, cy - full, cx + full, cy + full);
        canvas.drawRoundRect(rect, full * 0.62f, full * 0.62f, stroke);
        stroke.setColor(0xFFFFFFFF);
        stroke.setAlpha((int) (255 * shown));
        stroke.setStrokeWidth(dp(2.5f));
        final float k = r * t;
        path.reset();
        path.moveTo(cx - k * 0.38f, cy + k * 0.02f);
        path.lineTo(cx - k * 0.08f, cy + k * 0.32f);
        path.lineTo(cx + k * 0.42f, cy - k * 0.26f);
        canvas.drawPath(path, stroke);
    }
}

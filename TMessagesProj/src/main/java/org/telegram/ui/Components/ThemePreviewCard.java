package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;
import android.view.View;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.MaterialYou;

/** A small chat that shows the chosen colour and roundness before you leave the settings. */
public class ThemePreviewCard extends View {

    private static final int[] ROLES = {MaterialYou.R_SURFACE, MaterialYou.R_SURFACE_HIGH, MaterialYou.R_ON_SURFACE,
        MaterialYou.R_ON_SURFACE_VARIANT, MaterialYou.R_PRIMARY, MaterialYou.R_ON_PRIMARY, MaterialYou.R_PRIMARY_CONTAINER, MaterialYou.R_ON_PRIMARY_CONTAINER};
    /** What was on screen last, kept across the rebuild a new colour causes so the fade carries on from there. */
    private static int[] shown;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Springs.Value progress = new Springs.Value(this, 180f, 1f);
    private int[] from, target;

    public ThemePreviewCard(Context context) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        target = roles();
        from = shown != null ? shown : target;
    }

    private static int[] roles() {
        final int[] c = new int[ROLES.length];
        for (int i = 0; i < c.length; i++) {
            c[i] = MaterialYou.role(ROLES[i]);
        }
        return c;
    }

    /** The colour or the roundness changed. */
    public void refresh() {
        final int[] next = roles();
        if (!java.util.Arrays.equals(next, target)) {
            from = shown != null ? shown : target;
            target = next;
            progress.set(0f);
            progress.to(1f);
        }
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        progress.to(1f);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), dp(196));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final float p = Math.max(0f, Math.min(1f, progress.get()));
        final int[] c = new int[ROLES.length];
        for (int i = 0; i < c.length; i++) {
            c[i] = ColorUtils.blendARGB(from[i], target[i], p);
        }
        shown = c;
        final float left = dp(16), right = getWidth() - dp(16), top = dp(8), bottom = getHeight() - dp(8);
        final float bubble = MaterialYou.radius(17);
        round(canvas, left, top, right, bottom, MaterialYou.radius(20), c[0]);

        // avatar and name
        final float avatar = dpf2(16);
        final float ar = Math.min(avatar, avatar * 0.62f * MaterialYou.getCornerScale());
        round(canvas, left + dp(14), top + dp(12), left + dp(14) + 2 * avatar, top + dp(12) + 2 * avatar, ar, c[4]);
        text.setTypeface(AndroidUtilities.bold());
        text.setTextSize(dp(14));
        text.setColor(c[5]);
        text.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("Y", left + dp(14) + avatar, top + dp(12) + avatar + dp(5), text);
        text.setTextAlign(Paint.Align.LEFT);
        text.setColor(c[2]);
        canvas.drawText("Yologram", left + dp(56), top + dp(25), text);
        text.setTypeface(null);
        text.setTextSize(dp(12));
        text.setColor(c[3]);
        canvas.drawText(MaterialYou.s("theme preview", "предпросмотр темы"), left + dp(56), top + dp(41), text);

        text.setTextSize(dp(14));
        final String in = MaterialYou.s("How does it look?", "Как тебе такой цвет?");
        final String out = MaterialYou.s("Just right", "В самый раз");
        final float inTop = top + dp(56), outTop = inTop + dp(42);
        round(canvas, left + dp(14), inTop, left + dp(14) + text.measureText(in) + dp(28), inTop + dp(36), bubble, c[1]);
        text.setColor(c[2]);
        canvas.drawText(in, left + dp(28), inTop + dp(23), text);
        round(canvas, right - dp(14) - text.measureText(out) - dp(28), outTop, right - dp(14), outTop + dp(36), bubble, c[6]);
        text.setColor(c[7]);
        canvas.drawText(out, right - dp(28) - text.measureText(out), outTop + dp(23), text);

        // message field with the send button
        final float fieldTop = outTop + dp(44), fieldBottom = bottom - dp(8);
        final float h = fieldBottom - fieldTop;
        round(canvas, left + dp(14), fieldTop, right - dp(14) - h - dp(8), fieldBottom, MaterialYou.radius(17), c[1]);
        round(canvas, right - dp(14) - h, fieldTop, right - dp(14), fieldBottom, MaterialYou.radius(17), c[4]);
    }

    private void round(Canvas canvas, float l, float t, float r, float b, float radius, int color) {
        paint.setColor(color);
        rect.set(l, t, r, b);
        final float max = Math.min(rect.width(), rect.height()) / 2f;
        canvas.drawRoundRect(rect, Math.min(radius, max), Math.min(radius, max), paint);
    }
}

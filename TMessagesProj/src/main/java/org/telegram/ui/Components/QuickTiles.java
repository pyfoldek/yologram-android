package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.GhostMode;
import org.telegram.messenger.NullgramConfig;
import org.telegram.messenger.R;
import org.telegram.messenger.WsProxy;
import org.telegram.ui.ActionBar.MaterialYou;

/** Yologram's most used switches as quick-settings tiles: a pill while off, a filled rounded square while on. */
public class QuickTiles extends LinearLayout {

    public static final int HEIGHT_DP = 60 + 8 + 60 + 12;

    private interface Getter { boolean get(); }
    private interface Setter { void set(boolean on); }

    private final Tile[] tiles;

    public QuickTiles(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setPadding(dp(12), 0, dp(12), dp(12));
        tiles = new Tile[]{
            new Tile(context, R.drawable.msg_secret, MaterialYou.s("Ghost mode", "Призрак"), GhostMode::isOn, GhostMode::setOn),
            new Tile(context, R.drawable.msg_send, MaterialYou.s("Undo sending", "Отмена отправки"), NullgramConfig::undoSend, NullgramConfig::setUndoSend),
            new Tile(context, R.drawable.msg_language, MaterialYou.s("WS proxy", "WS-прокси"), WsProxy::isEnabled, WsProxy::setEnabled),
            new Tile(context, R.drawable.msg_theme, MaterialYou.s("AMOLED black", "Чёрный AMOLED"), MaterialYou::isAmoled, MaterialYou::setAmoled),
        };
        for (int i = 0; i < tiles.length; i += 2) {
            final LinearLayout row = new LinearLayout(context);
            row.setOrientation(HORIZONTAL);
            row.addView(tiles[i], LayoutHelper.createLinear(0, 60, 1f, 0, 0, 4, 0));
            row.addView(tiles[i + 1], LayoutHelper.createLinear(0, 60, 1f, 4, 0, 0, 0));
            addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 60, 0, i == 0 ? 0 : 8, 0, 0));
        }
    }

    /** The same switches exist on other screens. */
    public void refresh() {
        for (Tile t : tiles) {
            t.sync(false);
        }
    }

    private static class Tile extends LinearLayout {
        private final Getter getter;
        private final ImageView icon;
        private final TextView title, state;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Springs.Value on = new Springs.Value(this, 480f, 0.72f);
        private int tinted;
        private boolean painted;

        Tile(Context context, int iconRes, String name, Getter getter, Setter setter) {
            super(context);
            this.getter = getter;
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(dp(16), 0, dp(12), 0);
            setWillNotDraw(false);
            icon = new ImageView(context);
            icon.setImageResource(iconRes);
            icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            addView(icon, LayoutHelper.createLinear(24, 24, Gravity.CENTER_VERTICAL, 0, 0, 12, 0));
            final LinearLayout texts = new LinearLayout(context);
            texts.setOrientation(VERTICAL);
            title = new TextView(context);
            title.setText(name);
            title.setTextSize(14);
            title.setTypeface(AndroidUtilities.bold());
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            texts.addView(title);
            state = new TextView(context);
            state.setTextSize(12);
            state.setSingleLine(true);
            texts.addView(state);
            addView(texts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL));
            Springs.pressable(this).setOnClickListener(v -> {
                setter.set(!getter.get());
                sync(true);
                try {
                    performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
                } catch (Exception ignore) {
                }
            });
            sync(false);
        }

        void sync(boolean animated) {
            final boolean value = getter.get();
            state.setText(value ? MaterialYou.s("On", "Включено") : MaterialYou.s("Off", "Выключено"));
            if (animated) {
                on.to(value ? 1f : 0f);
            } else {
                on.set(value ? 1f : 0f);
            }
        }

        @Override
        public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setClassName("android.widget.Switch");
            info.setCheckable(true);
            info.setChecked(getter.get());
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final float t = Math.max(0f, Math.min(1f, on.get()));
            paint.setColor(ColorUtils.blendARGB(MaterialYou.role(MaterialYou.R_SURFACE_HIGH), MaterialYou.role(MaterialYou.R_PRIMARY), t));
            rect.set(0, 0, getWidth(), getHeight());
            // the shape follows the spring past its target, the colour does not
            final float r = Math.max(0f, AndroidUtilities.lerp(getHeight() / 2f, Math.min(getHeight() / 2f, MaterialYou.radius(18)), on.get()));
            canvas.drawRoundRect(rect, r, r, paint);
            final int ink = ColorUtils.blendARGB(MaterialYou.role(MaterialYou.R_ON_SURFACE), MaterialYou.role(MaterialYou.R_ON_PRIMARY), t);
            if (!painted || ink != tinted) {
                painted = true;
                tinted = ink;
                icon.setColorFilter(new PorterDuffColorFilter(ink, PorterDuff.Mode.SRC_IN));
                title.setTextColor(ink);
                state.setTextColor(ColorUtils.setAlphaComponent(ink, 190));
            }
        }
    }
}

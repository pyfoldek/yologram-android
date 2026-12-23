package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.MaterialYou;

/** The look shared by Yologram's own bottom sheets: a large title, rounded tonal cards, parts that spring in one after another. */
public class YologramSheet extends BottomSheet {

    protected final LinearLayout root;

    public YologramSheet(Context context, CharSequence title, CharSequence subtitle) {
        super(context, false);
        fixNavigationBar();
        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(22), dp(20), dp(20));
        root.addView(text(context, title, 22, MaterialYou.role(MaterialYou.R_ON_SURFACE), true));
        if (!TextUtils.isEmpty(subtitle)) {
            final TextView sub = text(context, subtitle, 14, MaterialYou.role(MaterialYou.R_ON_SURFACE_VARIANT), false);
            sub.setMaxLines(2);
            sub.setEllipsize(TextUtils.TruncateAt.END);
            root.addView(sub, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));
        }
        root.addView(new View(context), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 16));
        final ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(root);
        setCustomView(scroll);
    }

    public static TextView text(Context context, CharSequence t, int size, int color, boolean bold) {
        final TextView v = new TextView(context);
        v.setText(t);
        v.setTextSize(size);
        v.setTextColor(color);
        if (bold) {
            v.setTypeface(AndroidUtilities.bold());
        }
        return v;
    }

    public static GradientDrawable shape(int color, float radiusDp) {
        final GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(MaterialYou.radius(radiusDp));
        return d;
    }

    /** A tappable tile: icon on a coloured container, a name and a short explanation. */
    protected View tile(int icon, int tint, String title, String subtitle, boolean on, Runnable action) {
        final Context context = root.getContext();
        final LinearLayout l = new LinearLayout(context);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(14), dp(14), dp(14), dp(14));
        l.setBackground(shape(MaterialYou.role(on ? MaterialYou.R_PRIMARY_CONTAINER : MaterialYou.R_SURFACE_HIGHEST), 22));
        final ImageView iv = new ImageView(context);
        iv.setScaleType(ImageView.ScaleType.CENTER);
        iv.setImageResource(icon);
        iv.setColorFilter(new PorterDuffColorFilter(MaterialYou.harmonizedContainer(tint, true), PorterDuff.Mode.SRC_IN));
        iv.setBackground(shape(MaterialYou.harmonizedContainer(tint, false), 14));
        l.addView(iv, LayoutHelper.createLinear(40, 40, 0, 0, 0, 10));
        final int ink = MaterialYou.role(on ? MaterialYou.R_ON_PRIMARY_CONTAINER : MaterialYou.R_ON_SURFACE);
        l.addView(text(context, title, 15, ink, true));
        final TextView sub = text(context, subtitle, 13, ink, false);
        sub.setAlpha(0.75f);
        l.addView(sub, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));
        l.setContentDescription(title + ". " + subtitle);
        Springs.pressable(l).setOnClickListener(v -> {
            dismiss();
            action.run();
        });
        return l;
    }

    /** Two equal columns; an odd last view takes the whole width. */
    protected void grid(View... views) {
        for (int i = 0; i < views.length; i += 2) {
            final LinearLayout row = new LinearLayout(root.getContext());
            final boolean pair = i + 1 < views.length;
            row.addView(views[i], LayoutHelper.createLinear(0, LayoutHelper.MATCH_PARENT, 1f, 0, 0, pair ? 4 : 0, 0));
            if (pair) {
                row.addView(views[i + 1], LayoutHelper.createLinear(0, LayoutHelper.MATCH_PARENT, 1f, 4, 0, 0, 0));
            }
            root.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
        }
    }

    @Override
    public void show() {
        for (int i = 0; i < root.getChildCount(); i++) {
            Springs.appear(root.getChildAt(i), Math.min(i, 8));
        }
        super.show();
    }

    protected static LinearLayout.LayoutParams wide(int top, int bottom) {
        return LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 0, top, 0, bottom);
    }
}

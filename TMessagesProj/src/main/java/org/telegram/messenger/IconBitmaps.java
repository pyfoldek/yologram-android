package org.telegram.messenger;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;

import androidx.core.content.ContextCompat;

/**
 * Icons as bitmaps. Yologram ships most icons as vectors and icon packs replace them at run time;
 * BitmapFactory.decodeResource returns null for those, so they are drawn into a bitmap instead.
 */
public class IconBitmaps {

    /** Never null: an icon that cannot be loaded comes back as an empty 24dp bitmap. */
    public static Bitmap decode(Context context, int resId) {
        try {
            final Bitmap raster = BitmapFactory.decodeResource(context.getResources(), resId);
            if (raster != null) {
                return raster;
            }
            final Drawable d = ContextCompat.getDrawable(context, resId);
            if (d != null) {
                final int w = d.getIntrinsicWidth() > 0 ? d.getIntrinsicWidth() : AndroidUtilities.dp(24);
                final int h = d.getIntrinsicHeight() > 0 ? d.getIntrinsicHeight() : AndroidUtilities.dp(24);
                final Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                final Drawable own = d.mutate();
                own.setBounds(0, 0, w, h);
                own.draw(new Canvas(bitmap));
                return bitmap;
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
        return Bitmap.createBitmap(AndroidUtilities.dp(24), AndroidUtilities.dp(24), Bitmap.Config.ARGB_8888);
    }
}

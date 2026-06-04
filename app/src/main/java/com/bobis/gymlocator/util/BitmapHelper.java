package com.bobis.gymlocator.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

public final class BitmapHelper {

    @Nullable
    public static Drawable sizedDrawable(@NonNull Context ctx,
                                         @DrawableRes int res,
                                         int sizeDp) {
        Drawable d = ContextCompat.getDrawable(ctx, res);
        if (d == null) return null;
        int px = dp(ctx, sizeDp);
        Bitmap bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        d.setBounds(0, 0, px, px);
        d.draw(c);
        return new BitmapDrawable(ctx.getResources(), bmp);
    }

    public static int dp(@NonNull Context ctx, float dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp,
                ctx.getResources().getDisplayMetrics()));
    }

    private BitmapHelper() {}
}

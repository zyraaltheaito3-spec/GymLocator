package com.bobis.gymlocator.notification;

import android.content.Context;
import android.content.SharedPreferences;

public final class NotificationPrefs {

    public static final String PREFS = "gymlocator_notifications";
    public static final String K_NEW_GYMS = "new_gyms";
    public static final String K_PROMOS = "promos";
    public static final String K_FEES = "fees";

    public static boolean newGymsEnabled(Context ctx) {
        return read(ctx).getBoolean(K_NEW_GYMS, true);
    }

    public static boolean promosEnabled(Context ctx) {
        return read(ctx).getBoolean(K_PROMOS, true);
    }

    public static boolean feesEnabled(Context ctx) {
        return read(ctx).getBoolean(K_FEES, false);
    }

    public static boolean anyEnabled(Context ctx) {
        return newGymsEnabled(ctx) || promosEnabled(ctx) || feesEnabled(ctx);
    }

    private static SharedPreferences read(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private NotificationPrefs() {}
}

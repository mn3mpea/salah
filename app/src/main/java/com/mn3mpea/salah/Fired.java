package com.mn3mpea.salah;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;

/** علامة إن إشعار الصلاة اتبعت النهاردة، عشان ما يتبعتش مرتين. */
public final class Fired {

    private Fired() {
    }

    public static String today() {
        Calendar c = Calendar.getInstance();
        return c.get(Calendar.YEAR) + "-" + (c.get(Calendar.MONTH) + 1) + "-" + c.get(Calendar.DAY_OF_MONTH);
    }

    /** true لو ده أول مرة النهاردة. */
    public static boolean mark(Context c, int prayerIndex) {
        SharedPreferences p = c.getSharedPreferences("salah", Context.MODE_PRIVATE);
        String key = "fired_" + prayerIndex + "_" + today();
        if (p.getBoolean(key, false)) return false;
        p.edit().putBoolean(key, true).apply();
        return true;
    }
}

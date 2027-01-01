package com.mn3mpea.salah;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * القيم اللي أي تثبيت 4.x كان واقف عليها. بنحطها بس لو الإعداد مش موجود،
 * عشان أي تحديث أو إعادة تثبيت ترجّعه لظبطه هو، مش لظبط جديد.
 * مابنلمسش أي قيمة موجودة، ولا عدّاد، ولا تقدم ختمة.
 */
public final class Defaults {

    private Defaults() {
    }

    public static void apply(Context c) {
        SharedPreferences p = c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE);
        SharedPreferences.Editor e = p.edit();
        boolean changed = false;
        if (!p.contains("city")) {
            e.putInt("city", 0);
            changed = true;
        }
        if (!p.contains("method")) {
            e.putInt("method", 0);
            changed = true;
        }
        if (!p.contains("theme_mode")) {
            e.putInt("theme_mode", Ui.MODE_SYSTEM);
            changed = true;
        }
        if (!p.contains("reciter")) {
            e.putString("reciter", "alafasy");
            changed = true;
        }
        if (!p.contains("quran_size")) {
            e.putInt("quran_size", 21);
            changed = true;
        }
        if (!p.contains("quran_tajweed")) {
            e.putBoolean("quran_tajweed", true);
            changed = true;
        }
        if (changed) e.apply();
    }
}

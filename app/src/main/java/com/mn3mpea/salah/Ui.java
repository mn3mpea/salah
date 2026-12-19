package com.mn3mpea.salah;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.util.TypedValue;

/** الوضع الغامق والفاتح: تلقائي زي النظام، أو يختاره هو، والاختيار بيفضل محفوظ. */
public final class Ui {

    public static final String PREFS = "salah";
    public static final int MODE_SYSTEM = 0;
    public static final int MODE_DARK = 1;
    public static final int MODE_LIGHT = 2;
    public static final int MODE_BLACK = 3;

    public static int mode(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("theme_mode", MODE_SYSTEM);
    }

    public static void setMode(Context c, int m) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("theme_mode", m).apply();
    }

    public static boolean isDark(Context c) {
        int m = mode(c);
        if (m == MODE_DARK || m == MODE_BLACK) return true;
        if (m == MODE_LIGHT) return false;
        int ui = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return ui == Configuration.UI_MODE_NIGHT_YES;
    }

    public static int styleRes(Context c) {
        int m = mode(c);
        if (m == MODE_LIGHT) return R.style.AppTheme_Light;
        if (m == MODE_DARK) return R.style.AppTheme_Dark;
        if (m == MODE_BLACK) return R.style.AppTheme;
        return isDark(c) ? R.style.AppTheme : R.style.AppTheme_Light;
    }

    public static void apply(Activity a) {
        a.setTheme(styleRes(a));
    }

    public static int col(Context c, int attr) {
        TypedValue tv = new TypedValue();
        c.getTheme().resolveAttribute(attr, tv, true);
        return tv.data;
    }

    public static String modeLabel(Context c) {
        int m = mode(c);
        if (m == MODE_DARK) return "غامق";
        if (m == MODE_LIGHT) return "فاتح";
        if (m == MODE_BLACK) return "أسود";
        return "زي النظام (" + (isDark(c) ? "أسود" : "فاتح") + ")";
    }

    /** يلوّن الشعار بلون النص بتاع الوضع الحالي. */
    public static void tintLogo(Activity a) {
        android.view.View v = a.findViewById(R.id.icLogo);
        if (v instanceof android.widget.ImageView) {
            ((android.widget.ImageView) v).setColorFilter(col(a, R.attr.appFg));
        }
    }
}

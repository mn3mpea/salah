package com.mn3mpea.salah;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/**
 * المظهر: ليل (أسود وذهبي) أو نهار (ورق وحبر)، وبيتبع النظام لو المستخدم عايز.
 * وكمان بيحط الخطوط: أميري للنصوص الكبيرة، وIBM Plex Sans Arabic للواجهة.
 */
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

    public static void apply(final Activity a) {
        a.setTheme(styleRes(a));
        // الخطوط بتتحط بعد ما الشاشة تترسم، عشان تلحق كل العناصر
        a.getWindow().getDecorView().post(new Runnable() {
            @Override
            public void run() {
                polish(a.getWindow().getDecorView());
            }
        });
    }

    /** بيحط خط الواجهة على كل نص لسه من غير خط، وأميري على النصوص المعلّمة. */
    public static void polish(View root) {
        if (root == null) return;
        if (root instanceof TextView) {
            TextView tv = (TextView) root;
            Typeface tf = tv.getTypeface();
            boolean plain = tf == null || tf.equals(Typeface.DEFAULT) || tf.equals(Typeface.DEFAULT_BOLD);
            if (plain) {
                if ("display".equals(tv.getTag())) Type.display(tv, false);
                else Type.ui(tv);
                // الخط بيتغير بعد أول قياس، فلازم نعيد الرسم عشان مفيش سطر يتقطع
                tv.requestLayout();
                tv.invalidate();
            }
            return;
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) polish(g.getChildAt(i));
        }
    }

    public static int col(Context c, int attr) {
        TypedValue tv = new TypedValue();
        c.getTheme().resolveAttribute(attr, tv, true);
        return tv.data;
    }

    public static int gold(Context c) {
        return col(c, R.attr.appGold);
    }

    public static String modeLabel(Context c) {
        int m = mode(c);
        if (m == MODE_DARK) return "غامق";
        if (m == MODE_LIGHT) return "نهار";
        if (m == MODE_BLACK) return "ليل";
        return "زي النظام (" + (isDark(c) ? "ليل" : "نهار") + ")";
    }

    /** يلوّن الشعار بلون النص بتاع الوضع الحالي. */
    public static void tintLogo(Activity a) {
        View v = a.findViewById(R.id.icLogo);
        if (v instanceof android.widget.ImageView) {
            ((android.widget.ImageView) v).setColorFilter(col(a, R.attr.appFg));
        }
    }
}

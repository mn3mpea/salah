package com.mn3mpea.salah;

import android.content.Context;
import android.graphics.Typeface;
import android.widget.TextView;

/**
 * الخطوط: أميري للنصوص الكبيرة والقرآن والدعاء (رخصة SIL OFL 1.1)،
 * وIBM Plex Sans Arabic لواجهة التطبيق (رخصة SIL OFL 1.1).
 * الاتنين مدمجين في التطبيق وبيشتغلوا بدون إنترنت.
 */
public final class Type {

    private static Typeface display, displayBold, ui, uiLight, uiMedium;

    private static Typeface load(Context c, String name) {
        try {
            return Typeface.createFromAsset(c.getAssets(), "fonts/" + name);
        } catch (Throwable t) {
            return Typeface.DEFAULT;
        }
    }

    public static Typeface display(Context c) {
        if (display == null) display = load(c, "Amiri-Regular.ttf");
        return display;
    }

    public static Typeface displayBold(Context c) {
        if (displayBold == null) displayBold = load(c, "Amiri-Bold.ttf");
        return displayBold;
    }

    public static Typeface ui(Context c) {
        if (ui == null) ui = load(c, "IBMPlexSansArabic-Regular.ttf");
        return ui;
    }

    public static Typeface uiLight(Context c) {
        if (uiLight == null) uiLight = load(c, "IBMPlexSansArabic-Light.ttf");
        return uiLight;
    }

    public static Typeface uiMedium(Context c) {
        if (uiMedium == null) uiMedium = load(c, "IBMPlexSansArabic-Medium.ttf");
        return uiMedium;
    }

    /** نص كبير بالنص العربي الكلاسيكي. */
    public static void display(TextView tv, boolean bold) {
        tv.setTypeface(bold ? displayBold(tv.getContext()) : display(tv.getContext()));
    }

    /** نص الواجهة. */
    public static void ui(TextView tv) {
        tv.setTypeface(ui(tv.getContext()));
    }
}

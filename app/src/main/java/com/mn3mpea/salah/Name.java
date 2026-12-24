package com.mn3mpea.salah;

import android.content.Context;

/** اسم اللي بيفتح التطبيق — بيتحفظ، والافتراضي "أحمد". */
public final class Name {

    public static final String DEFAULT = "أحمد";

    private Name() {
    }

    /** اسم حساب جوجل لو فيه تسجيل، وإلا الافتراضي "أحمد" (النداء وقت الصلاة بيفضل بالاسم). */
    public static String get(Context c) {
        String g = Account.givenName(c);
        if (g != null && !g.trim().isEmpty()) return g.trim();
        String s = c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).getString("name", DEFAULT);
        if (s == null || s.trim().isEmpty()) return DEFAULT;
        return s.trim();
    }

    public static void set(Context c, String s) {
        String v = s == null ? "" : s.trim();
        c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).edit()
                .putString("name", v.isEmpty() ? DEFAULT : v).apply();
    }
}

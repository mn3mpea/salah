package com.mn3mpea.salah;

import android.content.Context;

/** حساب جوجل الاختياري: مين مسجل، والاسم اللي بيتنادي بيه، والتوكن بتاع النسخ الاحتياطي. */
public final class Account {

    private Account() {
    }

    public static boolean signedIn(Context c) {
        return !email(c).isEmpty();
    }

    public static String email(Context c) {
        return c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).getString("g_email", "");
    }

    public static String fullName(Context c) {
        return c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).getString("g_name", "");
    }

    /** الاسم الأول من حساب جوجل، أو فاضي لو مش مسجل. */
    public static String givenName(Context c) {
        String g = c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).getString("g_given", "");
        if (g == null) g = "";
        g = g.trim();
        if (!g.isEmpty()) return g;
        String f = fullName(c).trim();
        if (f.isEmpty()) return "";
        int i = f.indexOf(' ');
        return i > 0 ? f.substring(0, i) : f;
    }

    static void save(Context c, String email, String name, String given,
                     String access, String refresh, long expiresAt) {
        android.content.SharedPreferences.Editor e =
                c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).edit();
        e.putString("g_email", email == null ? "" : email);
        e.putString("g_name", name == null ? "" : name);
        e.putString("g_given", given == null ? "" : given);
        e.putString("g_access", access == null ? "" : access);
        if (refresh != null && !refresh.isEmpty()) e.putString("g_refresh", refresh);
        e.putLong("g_exp", expiresAt);
        e.apply();
    }

    static String access(Context c) {
        return c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).getString("g_access", "");
    }

    static String refresh(Context c) {
        return c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).getString("g_refresh", "");
    }

    static long expiresAt(Context c) {
        return c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).getLong("g_exp", 0);
    }

    public static String lastBackup(Context c) {
        return c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).getString("g_backup_at", "");
    }

    static void setLastBackup(Context c, String label) {
        c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).edit().putString("g_backup_at", label).apply();
    }

    public static void signOut(Context c) {
        c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).edit()
                .remove("g_email").remove("g_name").remove("g_given")
                .remove("g_access").remove("g_refresh").remove("g_exp")
                .remove("g_backup_at").apply();
    }
}

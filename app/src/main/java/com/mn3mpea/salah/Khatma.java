package com.mn3mpea.salah;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;

/** ختمة القرآن: خطة أيام، ورد يومي بالصفحات، ومتابعة اللي فات. كل حاجة على التليفون. */
public final class Khatma {

    public static final int TOTAL_PAGES = 604;

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE);
    }

    public static int days(Context c) {
        return p(c).getInt("kh_days", 0);
    }

    public static boolean active(Context c) {
        return days(c) > 0;
    }

    public static void start(Context c, int days) {
        p(c).edit()
                .putInt("kh_days", days)
                .putLong("kh_start", System.currentTimeMillis())
                .putInt("kh_done", 0)
                .putString("kh_last", "")
                .apply();
    }

    public static void reset(Context c) {
        p(c).edit().putInt("kh_days", 0).putInt("kh_done", 0).putString("kh_last", "").apply();
    }

    private static long dayNumber(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis() / 86400000L;
    }

    public static int dayIndex(Context c) {
        long start = p(c).getLong("kh_start", System.currentTimeMillis());
        int d = (int) (dayNumber(System.currentTimeMillis()) - dayNumber(start)) + 1;
        return Math.max(1, d);
    }

    public static int done(Context c) {
        return p(c).getInt("kh_done", 0);
    }

    /** اللي المفروض يكون خلصه لحد آخر اليوم ده. */
    public static int targetByDay(Context c, int day) {
        int d = days(c);
        if (d <= 0) return 0;
        double daily = TOTAL_PAGES / (double) d;
        int target = (int) Math.round(daily * day);
        return Math.min(TOTAL_PAGES, Math.max(0, target));
    }

    public static int todayPortion(Context c) {
        int target = targetByDay(c, Math.min(dayIndex(c), days(c)));
        return Math.max(0, target - done(c));
    }

    public static boolean markedToday(Context c) {
        return todayKey().equals(p(c).getString("kh_last", ""));
    }

    private static String todayKey() {
        Calendar cal = Calendar.getInstance();
        return cal.get(Calendar.YEAR) + "-" + (cal.get(Calendar.MONTH) + 1) + "-" + cal.get(Calendar.DAY_OF_MONTH);
    }

    public static void markToday(Context c) {
        int portion = todayPortion(c);
        if (portion <= 0) portion = 0;
        int next = Math.min(TOTAL_PAGES, done(c) + portion);
        p(c).edit().putInt("kh_done", next).putString("kh_last", todayKey()).apply();
    }

    /** نصيب صلاة واحدة من ورد اليوم: {أول صفحة, آخر صفحة} أو null. */
    public static int[] slice(Context c, int day, int k) {
        int total = targetByDay(c, day) - targetByDay(c, day - 1);
        if (total <= 0) return null;
        int part = total / 5, rem = total % 5;
        int start = targetByDay(c, day - 1) + 1;
        for (int i = 0; i < k; i++) start += part + (i < rem ? 1 : 0);
        int len = part + (k < rem ? 1 : 0);
        if (len <= 0) return null;
        return new int[]{start, start + len - 1};
    }

    /** يعلّم يوم معيّن إنه خلص (بيملا صفحاته). */
    public static void markDay(Context c, int day) {
        int target = targetByDay(c, day);
        p(c).edit().putInt("kh_done", target)
                .putString("kh_last", day == dayIndex(c) ? todayKey() : p(c).getString("kh_last", ""))
                .apply();
    }

    public static int left(Context c) {
        return Math.max(0, TOTAL_PAGES - done(c));
    }
}

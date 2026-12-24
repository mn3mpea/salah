package com.mn3mpea.salah;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Calendar;
import java.util.TimeZone;

/** جدولة إشعارات الصلوات القادمة. */
public final class PrayerAlarm {

    public static final String ACTION_PRAYER = "com.mn3mpea.salah.PRAYER";
    public static final String ACTION_TEST = "com.mn3mpea.salah.TEST";
    public static final String EXTRA_NAME = "name";
    public static final String EXTRA_TIME = "time";
    public static final String EXTRA_INDEX = "idx";

    private static final int SLOTS = 6;
    private static final int BASE = 100;

    private PrayerAlarm() {
    }

    public static boolean canExact(Context c) {
        if (Build.VERSION.SDK_INT >= 31) {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            return am != null && am.canScheduleExactAlarms();
        }
        return true;
    }

    public static boolean batteryUnrestricted(Context c) {
        if (Build.VERSION.SDK_INT < 23) return true;
        android.os.PowerManager pm = (android.os.PowerManager) c.getSystemService(Context.POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
    }

    /** يعيد جدولة الإشعارات من الإعدادات المحفوظة. */
    public static void reschedule(Context c) {
        SharedPreferences p = c.getSharedPreferences("salah", Context.MODE_PRIVATE);
        int city = p.getInt("city", 0);
        int method = p.getInt("method", 0);
        double lat = p.getFloat("lat", (float) Cities.LAT[0]);
        double lng = p.getFloat("lng", (float) Cities.LNG[0]);
        if (city >= 0 && city < Cities.LAT.length) {
            lat = Cities.LAT[city];
            lng = Cities.LNG[city];
        }
        schedule(c, lat, lng, method);
    }

    public static void schedule(Context c, double lat, double lng, int method) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        cancelAll(c, am);

        String[] names = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
        int[] idxs = {PrayerTimes.FAJR, PrayerTimes.DHUHR, PrayerTimes.ASR, PrayerTimes.MAGHRIB, PrayerTimes.ISHA};

        Calendar now = Calendar.getInstance();
        double tz = TimeZone.getDefault().getOffset(now.getTimeInMillis()) / 3600000.0;
        long nowMs = now.getTimeInMillis();
        boolean exact = canExact(c);

        int slot = 0;
        for (int dayOffset = 0; dayOffset < 2 && slot < SLOTS; dayOffset++) {
            Calendar day = (Calendar) now.clone();
            day.add(Calendar.DAY_OF_MONTH, dayOffset);
            Calendar midnight = (Calendar) day.clone();
            midnight.set(Calendar.HOUR_OF_DAY, 0);
            midnight.set(Calendar.MINUTE, 0);
            midnight.set(Calendar.SECOND, 0);
            midnight.set(Calendar.MILLISECOND, 0);
            long base = midnight.getTimeInMillis();

            double[] t = PrayerTimes.times(day.get(Calendar.YEAR), day.get(Calendar.MONTH) + 1,
                    day.get(Calendar.DAY_OF_MONTH), lat, lng, tz, method);

            for (int k = 0; k < idxs.length && slot < SLOTS; k++) {
                double h = t[idxs[k]];
                if (Double.isNaN(h)) continue;
                // نفس الدقيقة اللي بتتعرض في الشاشة، عشان الإشعار ما يسبقش الوقت اللي مكتوب
                long when = base + Math.round(h * 60.0) * 60000L;
                if (when <= nowMs + 30000L) continue;

                Intent i = new Intent(c, AlarmReceiver.class);
                i.setAction(ACTION_PRAYER);
                i.putExtra(EXTRA_NAME, names[k]);
                i.putExtra(EXTRA_TIME, MainActivity.formatTime(h));
                i.putExtra(EXTRA_INDEX, k);
                int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
                PendingIntent pi = PendingIntent.getBroadcast(c, BASE + slot, i, flags);

                if (exact) {
                    // منبه حقيقي زي منبه الساعة: بيصحّي الجهاز وبيظهر في شريط الحالة،
                    // وده أقوى نوع مسموح على أجهزة زي شاومي.
                    try {
                        am.setAlarmClock(new AlarmManager.AlarmClockInfo(when, pi), pi);
                    } catch (Throwable ignored) {
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
                    }
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
                }
                slot++;
            }
        }
    }

    public static void cancelAll(Context c, AlarmManager am) {
        for (int i = 0; i < SLOTS; i++) {
            Intent intent = new Intent(c, AlarmReceiver.class);
            intent.setAction(ACTION_PRAYER);
            int flags = PendingIntent.FLAG_NO_CREATE;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getBroadcast(c, BASE + i, intent, flags);
            if (pi != null) {
                am.cancel(pi);
                pi.cancel();
            }
        }
    }
}

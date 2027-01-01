package com.mn3mpea.salah;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.util.Log;

/**
 * صوت النداء على مسار المنبه: بنرفع صوت المنبه لأعلى درجة قبل ما النداء يبدأ،
 * وبيرجع زي ما كان أول ما النداء يخلص أو يتوقف، عشان تليفونه ميفضلش عالي بعد الصلاة.
 * لو التطبيق اتقتل والنداء شغال، أول ما يتفتح تاني بيرجّع الصوت القديم.
 */
public final class AdhanVolume {

    private static final String TAG = "SalahAdhan";
    private static final String PREFS = "salah";
    private static final String K_PREV = "alarm_vol_prev";
    private static final String K_AT = "alarm_vol_at";
    private static final long STALE_MS = 5 * 60 * 1000L;

    private AdhanVolume() {
    }

    /** بيرفع صوت المنبه لأعلى درجة. بيرجع الصوت اللي كان قبل كده، أو -1 لو معرفناش نقراه. */
    public static int raise(Context c) {
        try {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) {
                Log.w(TAG, "alarm volume: no audio manager");
                return -1;
            }
            int prev = am.getStreamVolume(AudioManager.STREAM_ALARM);
            int max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM);
            Log.i(TAG, "alarm volume before=" + prev + " max=" + max);
            try {
                am.setStreamVolume(AudioManager.STREAM_ALARM, max, 0);
            } catch (SecurityException se) {
                Log.w(TAG, "alarm volume refused by the system: " + se);
            }
            int now = am.getStreamVolume(AudioManager.STREAM_ALARM);
            Log.i(TAG, "alarm volume raised to " + now + " of " + max);
            if (now < max) {
                // وضع «صامت تمامًا» أو منع الصوت من النظام: بنسجّل وبنكمل، مش بنحارب اختياره
                Log.w(TAG, "alarm volume held down at " + now + " (silent mode or do not disturb)");
            }
            remember(c, prev);
            return prev;
        } catch (Throwable t) {
            Log.w(TAG, "alarm volume raise failed: " + t);
            return -1;
        }
    }

    /** بيرجّع صوت المنبه زي ما كان قبل النداء. */
    public static void restore(Context c, int prev) {
        if (prev < 0) {
            forget(c);
            return;
        }
        try {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return;
            am.setStreamVolume(AudioManager.STREAM_ALARM, prev, 0);
            Log.i(TAG, "alarm volume restored to " + am.getStreamVolume(AudioManager.STREAM_ALARM));
        } catch (Throwable t) {
            Log.w(TAG, "alarm volume restore failed: " + t);
        }
        forget(c);
    }

    /** لو النداء اتقطع والتطبيق اتقتل قبل ما يرجّع الصوت: أول ما يتفتح تاني بيرجّعه. */
    public static void recoverStale(Context c) {
        try {
            SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            if (!p.contains(K_PREV)) return;
            long at = p.getLong(K_AT, 0);
            if (System.currentTimeMillis() - at < STALE_MS) return;
            int prev = p.getInt(K_PREV, -1);
            Log.i(TAG, "stale alarm volume found from " + (System.currentTimeMillis() - at) / 1000 + "s ago");
            restore(c, prev);
        } catch (Throwable ignored) {
        }
    }

    private static void remember(Context c, int prev) {
        try {
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putInt(K_PREV, prev)
                    .putLong(K_AT, System.currentTimeMillis())
                    .apply();
        } catch (Throwable ignored) {
        }
    }

    private static void forget(Context c) {
        try {
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .remove(K_PREV)
                    .remove(K_AT)
                    .apply();
        } catch (Throwable ignored) {
        }
    }
}

package com.mn3mpea.salah;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * خدمة شغالة في الخلفية: بتضمن إن إشعار الصلاة يطلع في دقيقته بالظبط
 * حتى لو المنبه اتأخر على أجهزة زي شاومي. كل ٢٠ ثانية بتقارن الساعة بمواعيد الصلاة،
 * ولو دقيقة صلاة عدّت وما اتبعتش إشعار، بتبعتة فورًا.
 */
public class GuardService extends Service {

    private static final String CHANNEL = "guard";
    private static final int ONGOING_ID = 77;
    private static final int[] PRAYERS = {PrayerTimes.FAJR, PrayerTimes.DHUHR, PrayerTimes.ASR,
            PrayerTimes.MAGHRIB, PrayerTimes.ISHA};
    private static final String[] NAMES = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            try {
                check();
            } catch (Throwable ignored) {
            }
            handler.postDelayed(this, 20000);
        }
    };

    public static void start(Context c) {
        try {
            Intent i = new Intent(c, GuardService.class);
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
            else c.startService(i);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(ONGOING_ID, ongoing());
        handler.removeCallbacks(tick);
        handler.post(tick);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(tick);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private Notification ongoing() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "بقاء التطبيق شغال",
                    NotificationManager.IMPORTANCE_MIN);
            ch.setDescription("بيخلي إشعارات الصلاة تطلع في وقتها");
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(this, MainActivity.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, flags);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        b.setContentTitle("أوقات الصلاة شغالة")
                .setContentText("الإشعارات هتطلع في وقتها بإذن الله")
                .setSmallIcon(R.drawable.ic_stat_minaret)
                .setOngoing(true)
                .setContentIntent(pi);
        return b.build();
    }

    /** نص الإشعار: النداء + نصيب الصلاة دي من ورد الختمة. */
    static String reminder(Context c, int k, double h) {
        String body = "يا " + Name.get(c) + "، قوم صلّي";
        if (!Double.isNaN(h)) body += " — " + MainActivity.formatTime(h);
        try {
            if (Khatma.active(c)) {
                int day = Math.min(Khatma.dayIndex(c), Khatma.days(c));
                int[] sl = Khatma.slice(c, day, k);
                if (sl != null) {
                    body += "\nورد الختمة النهاردة: صفحة " + Quran.arabicNum(sl[0])
                            + " إلى " + Quran.arabicNum(sl[1]);
                }
            }
        } catch (Throwable ignored) {
        }
        return body;
    }

    private void check() {
        SharedPreferences p = getSharedPreferences("salah", MODE_PRIVATE);
        int city = p.getInt("city", 0);
        int method = p.getInt("method", 0);
        double lat = p.getFloat("lat", (float) Cities.LAT[0]);
        double lng = p.getFloat("lng", (float) Cities.LNG[0]);
        if (city >= 0 && city < Cities.LAT.length) {
            lat = Cities.LAT[city];
            lng = Cities.LNG[city];
        }
        Calendar now = Calendar.getInstance();
        double tz = TimeZone.getDefault().getOffset(now.getTimeInMillis()) / 3600000.0;
        double[] t = PrayerTimes.times(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1,
                now.get(Calendar.DAY_OF_MONTH), lat, lng, tz, method);
        String today = now.get(Calendar.YEAR) + "-" + (now.get(Calendar.MONTH) + 1) + "-"
                + now.get(Calendar.DAY_OF_MONTH);
        double nowH = now.get(Calendar.HOUR_OF_DAY) + now.get(Calendar.MINUTE) / 60.0
                + now.get(Calendar.SECOND) / 3600.0;
        for (int k = 0; k < PRAYERS.length; k++) {
            double h = t[PRAYERS[k]];
            if (Double.isNaN(h)) continue;
            if (nowH >= h && nowH < h + 2.0 / 60.0) {
                if (!Fired.mark(this, k)) continue;
                Notify.post(this, "حان وقت صلاة " + NAMES[k], reminder(this, k, h), 1);
                Adhan.speak(this, NAMES[k]);
            }
        }
    }
}

package com.mn3mpea.salah;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;

/** شاشة حالة الإشعارات: كل صلاحية بحالتها وزرار يفتح شاشة النظام الصح. */
public class NotifySetupActivity extends Activity {

    private TextView stNotif, stExact, stBattery, stAutostart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notify_setup);

        stNotif = findViewById(R.id.stNotif);
        stExact = findViewById(R.id.stExact);
        stBattery = findViewById(R.id.stBattery);
        stAutostart = findViewById(R.id.stAutostart);

        findViewById(R.id.btnNotif).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Build.VERSION.SDK_INT >= 33 && !Notify.allowed(NotifySetupActivity.this)) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 30);
                } else {
                    openNotificationSettings();
                }
            }
        });

        findViewById(R.id.btnExact).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Build.VERSION.SDK_INT >= 31) {
                    try {
                        startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:" + getPackageName())));
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        findViewById(R.id.btnBattery).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Build.VERSION.SDK_INT >= 23) {
                    try {
                        startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:" + getPackageName())));
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        findViewById(R.id.btnAutostart).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openAutostart();
            }
        });

        findViewById(R.id.btnTest).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                testNotification();
            }
        });
    }

    private void openNotificationSettings() {
        try {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(i);
        } catch (Exception ignored) {
        }
    }

    private void openAutostart() {
        String[] candidates = {"miui.intent.action.OP_AUTO_START", "miui.intent.action.APP_PERM_EDITOR"};
        for (String action : candidates) {
            try {
                Intent i = new Intent(action);
                i.addCategory(Intent.CATEGORY_DEFAULT);
                i.putExtra("extra_pkgname", getPackageName());
                startActivity(i);
                return;
            } catch (Exception ignored) {
            }
        }
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception ignored) {
        }
    }

    /** إشعار تجريبي بعد ٥ ثواني، بيمشي على نفس طريق المنبه الحقيقي. */
    private void testNotification() {
        AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(this, AlarmReceiver.class);
        i.setAction(PrayerAlarm.ACTION_TEST);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(this, 999, i, flags);
        long when = System.currentTimeMillis() + 5000;
        if (PrayerAlarm.canExact(this)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
        } else {
            am.set(AlarmManager.RTC_WAKEUP, when, pi);
        }
        stNotif.setText("تم: هيوصل إشعار تجريبي بعد ٥ ثواني");
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        update();
    }

    @Override
    protected void onResume() {
        super.onResume();
        update();
    }

    private void update() {
        boolean n = Notify.allowed(this);
        stNotif.setText(n ? "مسموح ✓" : "مش مسموح — مفيش إشعارات هتوصل");
        stNotif.setTextColor(Ui.col(this, n ? R.attr.appFg : R.attr.appDim));

        boolean e = PrayerAlarm.canExact(this);
        stExact.setText(e ? "مضبوط ✓ الإشعار بيجي في نفس الدقيقة"
                : "مش مضبوط — النظام ممكن يأخر الإشعار دقايق");
        stExact.setTextColor(Ui.col(this, e ? R.attr.appFg : R.attr.appDim));

        boolean b = PrayerAlarm.batteryUnrestricted(this);
        stBattery.setText(b ? "التطبيق مش متقيد ✓" : "النظام ممكن يقفل التطبيق ويضيع الإشعار");
        stBattery.setTextColor(Ui.col(this, b ? R.attr.appFg : R.attr.appDim));

        stAutostart.setText("على شاومي: فعّل «التشغيل التلقائي» عشان الإشعار يفضل شغال بعد ما تقفل التليفون");
        stAutostart.setTextColor(Ui.col(this, R.attr.appDim));
    }
}

package com.mn3mpea.salah;

import android.app.Activity;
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
                        return;
                    } catch (Exception ignored) {
                    }
                }
                openNotificationSettings();
            }
        });

        findViewById(R.id.btnBattery).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Build.VERSION.SDK_INT >= 23) {
                    try {
                        startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:" + getPackageName())));
                        return;
                    } catch (Exception ignored) {
                    }
                }
                openAppDetails();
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
                testAlarm();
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

    private void openAppDetails() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception ignored) {
        }
    }

    /** شاشة التشغيل التلقائي في شاومي، ولو مش موجودة نفتح بيانات التطبيق. */
    private void openAutostart() {
        String[] actions = {"miui.intent.action.OP_AUTO_START", "miui.intent.action.APP_PERM_EDITOR"};
        for (String action : actions) {
            try {
                Intent i = new Intent(action);
                i.addCategory(Intent.CATEGORY_DEFAULT);
                i.putExtra("extra_pkgname", getPackageName());
                startActivity(i);
                return;
            } catch (Exception ignored) {
            }
        }
        openAppDetails();
    }

    /** تجربة حقيقية: منبه من نفس مسار منبه الصلاة، بعد ٥ ثواني. */
    private void testAlarm() {
        if (!Notify.allowed(this)) {
            stNotif.setText("الإشعارات مقفولة للتطبيق — افتح الإعدادات واسمح بالإشعارات، وبعدين جرّب تاني.");
            openNotificationSettings();
            return;
        }
        PrayerAlarm.testIn(this, 5);
        stNotif.setText("تمام: بعد ٥ ثواني هيوصل الإشعار والنداء. اقفل التطبيق واقفل الشاشة وسيبه، لازم يوصل برضه.");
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
        stExact.setText(e ? "مضبوط ✓ المنبه بيصحّي التليفون في نفس الدقيقة"
                : "مش مضبوط — النظام ممكن يأخر الإشعار. دوس الزرار واسمح بالمنبه الدقيق");
        stExact.setTextColor(Ui.col(this, e ? R.attr.appFg : R.attr.appDim));

        boolean b = PrayerAlarm.batteryUnrestricted(this);
        stBattery.setText(b ? "من غير قيود ✓"
                : "النظام ممكن يقفل التطبيق ويأخر الإشعار — خلي البطارية «بدون قيود» (No restrictions)");
        stBattery.setTextColor(Ui.col(this, b ? R.attr.appFg : R.attr.appDim));

        stAutostart.setText("الإعدادات ← التطبيقات ← إدارة التطبيقات ← أوقات الصلاة ← التشغيل التلقائي (Autostart): فعّله\n"
                + "ونفس الشاشة: حفظ الطاقة (Battery saver) ← بدون قيود (No restrictions)");
        stAutostart.setTextColor(Ui.col(this, R.attr.appDim));
    }
}

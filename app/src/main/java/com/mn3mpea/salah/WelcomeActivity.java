package com.mn3mpea.salah;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

/** شاشة أول تشغيل: تطلب الإشعارات والموقع مرة واحدة، ولو رفض يفضل التطبيق شغال. */
public class WelcomeActivity extends Activity {

    private static final int REQ_NOTIF = 10;
    private static final int REQ_LOC = 11;

    private TextView stNotif, stLoc, btnNotif, btnLoc;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        stNotif = findViewById(R.id.stNotif);
        stLoc = findViewById(R.id.stLoc);
        btnNotif = findViewById(R.id.btnNotif);
        btnLoc = findViewById(R.id.btnLoc);

        btnNotif.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                askNotifications();
            }
        });
        btnLoc.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                askLocation();
            }
        });
        findViewById(R.id.btnStart).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finishOnboarding();
            }
        });

        updateUi();

        if (!Notify.allowed(this)) {
            askNotifications();
        }
    }

    private void askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && !Notify.allowed(this)) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_NOTIF);
        } else if (!Notify.allowed(this)) {
            openNotificationSettings();
        }
    }

    private void askLocation() {
        if (LocationHelper.hasPermission(this)) {
            updateUi();
            return;
        }
        if (Build.VERSION.SDK_INT >= 23) {
            requestPermissions(new String[]{"android.permission.ACCESS_FINE_LOCATION",
                    "android.permission.ACCESS_COARSE_LOCATION"}, REQ_LOC);
        }
    }

    private void openNotificationSettings() {
        try {
            Intent i = new Intent("android.settings.APP_NOTIFICATION_SETTINGS");
            i.putExtra("android.provider.extra.APP_PACKAGE", getPackageName());
            startActivity(i);
        } catch (Exception ignored) {
        }
    }

    private void updateUi() {
        boolean n = Notify.allowed(this);
        stNotif.setText(n ? "مسموح ✓" : "مش مسموح — تقدر تفتحه بعدين");
        stNotif.setTextColor(Ui.col(this, n ? R.attr.appFg : R.attr.appDim));
        btnNotif.setText(n ? "مفعّل" : "اسمح بالإشعارات");

        boolean l = LocationHelper.hasPermission(this);
        stLoc.setText(l ? "مسموح ✓" : "مش مسموح — هتختار المدينة بنفسك");
        stLoc.setTextColor(Ui.col(this, l ? R.attr.appFg : R.attr.appDim));
        btnLoc.setText(l ? "مفعّل" : "اسمح بالموقع");
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        updateUi();
        if (requestCode == REQ_NOTIF) {
            if (!LocationHelper.hasPermission(this)) {
                askLocation();
            }
        }
    }

    private void finishOnboarding() {
        SharedPreferences p = getSharedPreferences("salah", MODE_PRIVATE);
        p.edit().putBoolean("onboarded", true).apply();
        if (!p.contains("city")) {
            p.edit().putInt("city", -1).apply();
        }
        finish();
    }

    @Override
    public void onBackPressed() {
        finishOnboarding();
    }
}

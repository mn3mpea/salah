package com.mn3mpea.salah;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (PrayerAlarm.ACTION_TEST.equals(action)) {
            Alerts.test(context);
            return;
        }
        String name = intent.getStringExtra(PrayerAlarm.EXTRA_NAME);
        String time = intent.getStringExtra(PrayerAlarm.EXTRA_TIME);
        int idx = intent.getIntExtra(PrayerAlarm.EXTRA_INDEX, -1);
        if (name == null) name = "الصلاة";
        // الإشعار والنداء بيطلعوا من نفس المسار ده، مرة واحدة بس لكل صلاة
        Alerts.prayer(context, idx, name, time);
        PrayerAlarm.reschedule(context);
    }
}

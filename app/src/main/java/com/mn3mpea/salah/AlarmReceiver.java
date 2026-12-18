package com.mn3mpea.salah;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (PrayerAlarm.ACTION_TEST.equals(action)) {
            Notify.post(context, "إشعار تجريبي", "لو وصل الإشعار ده، يبقى الإشعارات شغالة على التليفون.", 999);
            return;
        }
        String name = intent.getStringExtra(PrayerAlarm.EXTRA_NAME);
        String time = intent.getStringExtra(PrayerAlarm.EXTRA_TIME);
        if (name == null) name = "الصلاة";
        Notify.post(context, "حان وقت صلاة " + name, "يا أحمد، قوم صلّي" + (time == null ? "" : " — " + time), 1);
        PrayerAlarm.reschedule(context);
    }
}

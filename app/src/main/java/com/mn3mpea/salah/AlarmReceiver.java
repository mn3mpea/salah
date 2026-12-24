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
        int idx = intent.getIntExtra(PrayerAlarm.EXTRA_INDEX, -1);
        if (name == null) name = "الصلاة";
        if (idx >= 0 && !Fired.mark(context, idx)) {
            PrayerAlarm.reschedule(context);
            return;
        }
        String body = "يا " + Name.get(context) + "، قوم صلّي" + (time == null ? "" : " - " + time);
        if (idx >= 0) {
            try {
                if (Khatma.active(context)) {
                    int day = Math.min(Khatma.dayIndex(context), Khatma.days(context));
                    int[] sl = Khatma.slice(context, day, idx);
                    if (sl != null) {
                        body += "\nورد الختمة النهاردة: صفحة " + Quran.arabicNum(sl[0])
                                + " إلى " + Quran.arabicNum(sl[1]);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        Notify.post(context, "حان وقت صلاة " + name, body, 1);
        Adhan.speak(context, name);
        GuardService.start(context);
        PrayerAlarm.reschedule(context);
    }
}

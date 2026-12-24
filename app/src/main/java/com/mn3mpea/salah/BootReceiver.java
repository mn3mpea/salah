package com.mn3mpea.salah;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        PrayerAlarm.reschedule(context);
        GuardService.start(context);
    }
}

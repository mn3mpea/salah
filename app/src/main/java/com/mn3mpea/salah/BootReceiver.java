package com.mn3mpea.salah;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** بعد ما التليفون يقفل ويفتح، أو بعد تحديث التطبيق، أو لو الوقت اتغير: نعيد جدولة المنبهات. */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        PrayerAlarm.reschedule(context);
        // لو التليفون قفل والنداء شغال، صوت المنبه بيرجع زي ما كان
        AdhanVolume.recoverStale(context);
    }
}

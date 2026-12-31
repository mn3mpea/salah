package com.mn3mpea.salah;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;

import java.util.Locale;

/**
 * بيطلع الإشعار والنداء مع بعض في نفس اللحظة.
 * الإشعار نفسه هو إشعار الخدمة، فالصوت مش بيتقطع لو التطبيق مقفول أو الشاشة مقفولة،
 * ولما النداء يخلص الإشعار بيفضل في الشريط (مش بيتشال).
 */
public class AdhanService extends Service {

    private static final String TAG = "SalahAdhan";
    private static final String EXTRA_TITLE = "title";
    private static final String EXTRA_BODY = "body";
    private static final String EXTRA_SPEECH = "speech";
    private static final int NOTIF_ID = 1;
    private static final long MAX_MS = 30000L;

    private TextToSpeech tts;
    private PowerManager.WakeLock wake;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable giveUp = new Runnable() {
        @Override
        public void run() {
            Log.w(TAG, "adhan timeout");
            finish();
        }
    };

    /** بيبدأ الخدمة. لو النظام رفضها، بيطلع الإشعار وينطق النداء من غير خدمة. */
    public static void play(Context c, String title, String body, String speech) {
        Intent i = new Intent(c, AdhanService.class);
        i.putExtra(EXTRA_TITLE, title);
        i.putExtra(EXTRA_BODY, body);
        i.putExtra(EXTRA_SPEECH, speech);
        try {
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
            else c.startService(i);
        } catch (Throwable t) {
            Log.w(TAG, "service refused: " + t);
            Notify.post(c, title, body, NOTIF_ID);
            Adhan.speak(c, speech);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String title = intent == null ? null : intent.getStringExtra(EXTRA_TITLE);
        String body = intent == null ? null : intent.getStringExtra(EXTRA_BODY);
        String speech = intent == null ? null : intent.getStringExtra(EXTRA_SPEECH);
        if (title == null) title = "حان وقت الصلاة";
        if (body == null) body = "قوم صلّي";
        if (speech == null) speech = "قوم صلّي";

        // إشعار الصلاة نفسه هو إشعار الخدمة: مفيش إشعار زيادة، والصوت مش بيتقطع.
        try {
            startForeground(NOTIF_ID, Notify.build(this, title, body, NOTIF_ID));
        } catch (Throwable t) {
            Log.w(TAG, "startForeground failed: " + t);
            Notify.post(this, title, body, NOTIF_ID);
        }
        acquireWake();
        handler.removeCallbacks(giveUp);
        handler.postDelayed(giveUp, MAX_MS);
        speak(speech);
        return START_NOT_STICKY;
    }

    private void speak(final String line) {
        Log.i(TAG, "adhan start: " + line);
        try {
            tts = new TextToSpeech(getApplicationContext(), new TextToSpeech.OnInitListener() {
                @Override
                public void onInit(int status) {
                    if (status != TextToSpeech.SUCCESS) {
                        Log.w(TAG, "tts init failed: " + status);
                        finish();
                        return;
                    }
                    try {
                        int r = tts.setLanguage(new Locale("ar"));
                        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                            Log.w(TAG, "arabic voice missing on this phone");
                            tts.setLanguage(Locale.getDefault());
                        }
                        tts.setSpeechRate(0.92f);
                        if (Build.VERSION.SDK_INT >= 21) {
                            tts.setAudioAttributes(new android.media.AudioAttributes.Builder()
                                    .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build());
                        }
                        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                            @Override
                            public void onStart(String id) {
                                Log.i(TAG, "adhan speaking");
                            }

                            @Override
                            public void onDone(String id) {
                                Log.i(TAG, "adhan done");
                                finish();
                            }

                            @Override
                            public void onError(String id) {
                                Log.w(TAG, "adhan error");
                                finish();
                            }
                        });
                        tts.speak(line, TextToSpeech.QUEUE_FLUSH, null, "adhan");
                    } catch (Throwable t) {
                        Log.w(TAG, "tts setup failed: " + t);
                        finish();
                    }
                }
            });
        } catch (Throwable t) {
            Log.w(TAG, "tts create failed: " + t);
            finish();
        }
    }

    private void acquireWake() {
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm == null) return;
            wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "salah:adhan");
            wake.setReferenceCounted(false);
            wake.acquire(MAX_MS + 10000L);
        } catch (Throwable ignored) {
        }
    }

    private void releaseWake() {
        try {
            if (wake != null && wake.isHeld()) wake.release();
        } catch (Throwable ignored) {
        }
        wake = null;
    }

    private void finish() {
        handler.removeCallbacks(giveUp);
        try {
            if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_DETACH);
            else stopForeground(false);
        } catch (Throwable ignored) {
        }
        releaseWake();
        try {
            if (tts != null) {
                tts.stop();
                tts.shutdown();
            }
        } catch (Throwable ignored) {
        }
        tts = null;
        stopSelf();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(giveUp);
        releaseWake();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}

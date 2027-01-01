package com.mn3mpea.salah;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;

/**
 * بيطلع الإشعار والنداء مع بعض في نفس اللحظة.
 * الإشعار زي ما هو، والصوت بقى أذان الحرم المكي المحفوظ جوّه التطبيق،
 * فبيشتغل من غير نت، والشاشة مقفولة، والتطبيق مقفول.
 * لو الملف ما اشتغلش لأي سبب، بيرجع للنداء بالكلام بدل ما يبقى سكوت.
 */
public class AdhanService extends Service {

    private static final String TAG = "SalahAdhan";
    public static final String ACTION_STOP = "com.mn3mpea.salah.STOP_ADHAN";
    private static final String EXTRA_TITLE = "title";
    private static final String EXTRA_BODY = "body";
    private static final String EXTRA_SPEECH = "speech";
    private static final int NOTIF_ID = 1;
    private static final long MAX_MS = 240000L;

    private MediaPlayer player;
    private PowerManager.WakeLock wake;
    private String title;
    private String body;
    private String speech;
    private boolean usingTts;
    private boolean finished;
    private int prevVolume = -1;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable giveUp = new Runnable() {
        @Override
        public void run() {
            Log.w(TAG, "adhan timeout");
            finish();
        }
    };

    private final Runnable progress = new Runnable() {
        @Override
        public void run() {
            if (player == null || finished) return;
            try {
                Log.i(TAG, "adhan playing " + (player.getCurrentPosition() / 1000)
                        + "s of " + (player.getDuration() / 1000) + "s");
            } catch (Throwable ignored) {
            }
            handler.postDelayed(this, 5000);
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
            // بنشغّل أذان الحرم من غير خدمة بدل ما نسيبه سكوت
            Adhan.playFile(c, speech, null);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            Log.i(TAG, "adhan stopped by the user");
            finish();
            return START_NOT_STICKY;
        }
        if (intent != null) {
            String t = intent.getStringExtra(EXTRA_TITLE);
            String b = intent.getStringExtra(EXTRA_BODY);
            String s = intent.getStringExtra(EXTRA_SPEECH);
            if (t != null) title = t;
            if (b != null) body = b;
            if (s != null) speech = s;
        }
        if (title == null) title = "حان وقت الصلاة";
        if (body == null) body = "قوم صلّي";
        if (speech == null) speech = "قوم صلّي";

        // إشعار الصلاة نفسه هو إشعار الخدمة: مفيش إشعار زيادة، والصوت مش بيتقطع.
        try {
            startForeground(NOTIF_ID, Notify.build(this, title, body, NOTIF_ID, true));
        } catch (Throwable t) {
            Log.w(TAG, "startForeground failed: " + t);
            Notify.post(this, title, body, NOTIF_ID);
        }
        acquireWake();
        handler.removeCallbacks(giveUp);
        handler.postDelayed(giveUp, MAX_MS);
        startAudio();
        return START_NOT_STICKY;
    }

    /** أذان الحرم من ملف جوّه التطبيق، على مسار المنبه. */
    private void startAudio() {
        try {
            // صوت المنبه لأعلى درجة قبل النداء، ونرجّعه زي ما كان أول ما يخلص
            prevVolume = AdhanVolume.raise(this);
            player = new MediaPlayer();
            if (Build.VERSION.SDK_INT >= 21) {
                player.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build());
            }
            player.setVolume(1f, 1f);
            Log.i(TAG, "player volume 1.0");
            Adhan.playResource(this, player, false);
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer mp) {
                    Log.i(TAG, "adhan audio ready: " + mp.getDuration() + " ms, usage=ALARM");
                    try {
                        mp.start();
                        Log.i(TAG, "adhan audio started");
                    } catch (Throwable t) {
                        Log.w(TAG, "adhan audio start failed: " + t);
                        fallbackToSpeech();
                        return;
                    }
                    handler.postDelayed(progress, 5000);
                }
            });
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mp) {
                    Log.i(TAG, "adhan audio done");
                    finish();
                }
            });
            player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer mp, int what, int extra) {
                    Log.w(TAG, "adhan audio error what=" + what + " extra=" + extra);
                    // جرّب النسخة القصيرة WAV قبل ما تسيب النداء للكلام
                    try {
                        releasePlayer();
                        player = new MediaPlayer();
                        if (Build.VERSION.SDK_INT >= 21) {
                            player.setAudioAttributes(new AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_ALARM)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build());
                        }
                        player.setVolume(1f, 1f);
                        Adhan.playResource(AdhanService.this, player, true);
                        player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                            @Override
                            public void onPrepared(MediaPlayer p2) {
                                p2.start();
                                Log.i(TAG, "wav fallback playing");
                            }
                        });
                        player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                            @Override
                            public void onCompletion(MediaPlayer p2) {
                                Log.i(TAG, "wav fallback done");
                                finish();
                            }
                        });
                        player.prepareAsync();
                    } catch (Throwable t) {
                        Log.w(TAG, "wav fallback failed: " + t);
                        fallbackToSpeech();
                    }
                    return true;
                }
            });
            player.prepareAsync();
        } catch (Throwable t) {
            Log.w(TAG, "adhan audio failed: " + t);
            fallbackToSpeech();
        }
    }

    /** لو الصوت ما اشتغلش: النداء بالكلام زي النسخة اللي قبل كده. */
    private void fallbackToSpeech() {
        if (usingTts || finished) return;
        usingTts = true;
        Log.w(TAG, "falling back to the spoken call");
        releasePlayer();
        Adhan.speak(this, speech, new Runnable() {
            @Override
            public void run() {
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        Log.i(TAG, "spoken call done");
                        finish();
                    }
                });
            }
        });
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

    private void releasePlayer() {
        try {
            if (player != null) {
                if (player.isPlaying()) player.stop();
                player.release();
            }
        } catch (Throwable ignored) {
        }
        player = null;
    }

    private void finish() {
        if (finished) return;
        finished = true;
        handler.removeCallbacksAndMessages(null);
        releasePlayer();
        AdhanVolume.restore(this, prevVolume);
        prevVolume = -1;
        releaseWake();
        try {
            if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_DETACH);
            else stopForeground(false);
        } catch (Throwable ignored) {
        }
        // الإشعار بيفضل في الشريط، بس من غير زرار الإيقاف
        if (title != null) Notify.post(this, title, body, NOTIF_ID);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        releasePlayer();
        AdhanVolume.restore(this, prevVolume);
        prevVolume = -1;
        releaseWake();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}

package com.mn3mpea.salah;

import android.content.Context;
import android.os.Build;
import android.speech.tts.TextToSpeech;
import android.util.Log;

import java.util.Locale;

/** النداء من غير خدمة: احتياطي لو النظام رفض يشغّل الخدمة. */
public final class Adhan {

    private static final String TAG = "SalahAdhan";
    private static TextToSpeech tts;

    private Adhan() {
    }

    public static void speak(final Context c, final String line) {
        try {
            tts = new TextToSpeech(c.getApplicationContext(), new TextToSpeech.OnInitListener() {
                @Override
                public void onInit(int status) {
                    if (status != TextToSpeech.SUCCESS) {
                        Log.w(TAG, "fallback tts init failed: " + status);
                        return;
                    }
                    try {
                        int r = tts.setLanguage(new Locale("ar"));
                        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                            tts.setLanguage(Locale.getDefault());
                        }
                        tts.setSpeechRate(0.92f);
                        if (Build.VERSION.SDK_INT >= 21) {
                            tts.setAudioAttributes(new android.media.AudioAttributes.Builder()
                                    .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build());
                        }
                        tts.speak(line, TextToSpeech.QUEUE_FLUSH, null, "adhan");
                        Log.i(TAG, "fallback adhan speaking");
                    } catch (Throwable t) {
                        Log.w(TAG, "fallback tts failed: " + t);
                    }
                }
            });
        } catch (Throwable t) {
            Log.w(TAG, "fallback tts create failed: " + t);
        }
    }
}

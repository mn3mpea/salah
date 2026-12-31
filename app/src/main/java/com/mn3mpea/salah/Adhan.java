package com.mn3mpea.salah;

import android.content.Context;
import android.os.Build;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;

import java.util.Locale;

/** النداء بالكلام: احتياطي لو أذان الحرم اللي جوّه التطبيق ما اشتغلش. */
public final class Adhan {

    private static final String TAG = "SalahAdhan";
    private static TextToSpeech tts;

    private Adhan() {
    }

    public static void speak(Context c, String line) {
        speak(c, line, null);
    }

    public static void speak(final Context c, final String line, final Runnable onDone) {
        try {
            tts = new TextToSpeech(c.getApplicationContext(), new TextToSpeech.OnInitListener() {
                @Override
                public void onInit(int status) {
                    if (status != TextToSpeech.SUCCESS) {
                        Log.w(TAG, "fallback tts init failed: " + status);
                        done(onDone);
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
                        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                            @Override
                            public void onStart(String id) {
                                Log.i(TAG, "spoken call speaking");
                            }

                            @Override
                            public void onDone(String id) {
                                done(onDone);
                            }

                            @Override
                            public void onError(String id) {
                                done(onDone);
                            }
                        });
                        tts.speak(line, TextToSpeech.QUEUE_FLUSH, null, "adhan");
                        Log.i(TAG, "fallback adhan speaking");
                    } catch (Throwable t) {
                        Log.w(TAG, "fallback tts failed: " + t);
                        done(onDone);
                    }
                }
            });
        } catch (Throwable t) {
            Log.w(TAG, "fallback tts create failed: " + t);
            done(onDone);
        }
    }

    private static void done(Runnable r) {
        if (r != null) r.run();
    }
}

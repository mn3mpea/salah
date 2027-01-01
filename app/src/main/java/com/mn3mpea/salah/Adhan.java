package com.mn3mpea.salah;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;

import java.util.Locale;

/** النداء من غير خدمة: أذان الحرم من الملف، ولو الملف ما اشتغلش، النداء بالكلام. */
public final class Adhan {

    private static final String TAG = "SalahAdhan";
    private static TextToSpeech tts;

    private Adhan() {
    }

    /** بيشغّل أذان الحرم من غير خدمة (لو النظام رفض يشغّل الخدمة). */
    public static void playFile(final Context c, final String speech, final Runnable onDone) {
        final int prevVolume = AdhanVolume.raise(c);
        try {
            final MediaPlayer mp = new MediaPlayer();
            if (Build.VERSION.SDK_INT >= 21) {
                mp.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build());
            }
            mp.setVolume(1f, 1f);
            AssetFileDescriptor afd = c.getResources().openRawResourceFd(R.raw.adhan_haram);
            mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer p) {
                    try {
                        p.start();
                        Log.i(TAG, "inline adhan started: " + p.getDuration() + " ms");
                    } catch (Throwable t) {
                        Log.w(TAG, "inline adhan start failed: " + t);
                        AdhanVolume.restore(c, prevVolume);
                        done(onDone);
                    }
                }
            });
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer p) {
                    Log.i(TAG, "inline adhan done");
                    try {
                        p.release();
                    } catch (Throwable ignored) {
                    }
                    AdhanVolume.restore(c, prevVolume);
                    done(onDone);
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer p, int what, int extra) {
                    Log.w(TAG, "inline adhan error what=" + what + " extra=" + extra);
                    try {
                        p.release();
                    } catch (Throwable ignored) {
                    }
                    AdhanVolume.restore(c, prevVolume);
                    speak(c, speech, onDone);
                    return true;
                }
            });
            mp.prepareAsync();
        } catch (Throwable t) {
            Log.w(TAG, "inline adhan failed: " + t);
            AdhanVolume.restore(c, prevVolume);
            speak(c, speech, onDone);
        }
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

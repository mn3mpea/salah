package com.mn3mpea.salah;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

/** نداء صوتي بالاسم وقت الصلاة، من سماعة التليفون. */
public final class Adhan {

    private static TextToSpeech tts;
    private static boolean ready;

    private Adhan() {
    }

    public static void speak(final Context c, final String prayer) {
        final String line = "يا " + Name.get(c) + "، قوم صلّي. حان وقت صلاة " + prayer;
        try {
            if (tts == null) {
                tts = new TextToSpeech(c.getApplicationContext(), new TextToSpeech.OnInitListener() {
                    @Override
                    public void onInit(int status) {
                        if (status != TextToSpeech.SUCCESS) return;
                        try {
                            int r = tts.setLanguage(new Locale("ar"));
                            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                                tts.setLanguage(Locale.getDefault());
                            }
                            tts.setSpeechRate(0.92f);
                            ready = true;
                            say(line);
                        } catch (Throwable ignored) {
                        }
                    }
                });
            } else if (ready) {
                say(line);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void say(String line) {
        try {
            tts.speak(line, TextToSpeech.QUEUE_FLUSH, null, "adhan");
        } catch (Throwable ignored) {
        }
    }
}

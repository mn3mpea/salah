package com.mn3mpea.salah;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

/** تحية بالاسم أول ما التطبيق يفتح، بالصوت. */
public final class Greeting {

    private static TextToSpeech tts;
    private static boolean ready;
    private static String pending;

    private Greeting() {
    }

    public static void speak(final Context c, String name) {
        pending = "أهلاً يا " + name;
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
                            tts.setSpeechRate(0.95f);
                            ready = true;
                            if (pending != null) say(pending);
                        } catch (Throwable ignored) {
                        }
                    }
                });
            } else if (ready) {
                say(pending);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void say(String line) {
        try {
            tts.speak(line, TextToSpeech.QUEUE_FLUSH, null, "greeting");
        } catch (Throwable ignored) {
        }
    }
}

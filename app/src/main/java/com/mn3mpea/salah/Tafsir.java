package com.mn3mpea.salah;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Locale;

/** التفسير الميسر لكل آية، محفوظ داخل التطبيق. النسخة: تفسير الميسر المنشور على Quran.com. */
public final class Tafsir {

    public static final String EDITION = "التفسير الميسر — نسخة Quran.com";

    private static int cachedSurah = -1;
    private static String[] cached;

    private static String[] load(Context c, int surah) {
        if (surah == cachedSurah && cached != null) return cached;
        String[] out = new String[0];
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(
                    c.getAssets().open(String.format(Locale.US, "tafsir/%03d.txt", surah)), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            r.close();
            out = sb.toString().split("\n");
        } catch (Exception ignored) {
        }
        cached = out;
        cachedSurah = surah;
        return out;
    }

    public static String ayah(Context c, int surah, int ayah) {
        String[] all = load(c, surah);
        if (ayah >= 1 && ayah <= all.length) return all[ayah - 1];
        return "";
    }
}

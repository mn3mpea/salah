package com.mn3mpea.salah;

import android.content.Context;
import android.graphics.Typeface;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * نص المصحف مقسوم على صفحات المصحف المدني (١..٦٠٤) زي ما هو في فهرس الصفحات،
 * مع خط المصحف المحفوظ جوّه التطبيق.
 */
public final class QuranText {

    public static final int PAGES = 604;

    private static Typeface font;
    private static int[][] starts;
    private static final Map<Integer, String[]> SURAH_TEXT = new HashMap<>();

    private QuranText() {
    }

    /** خط المصحف (أميري قرآن) المحفوظ في assets، مش خط الجهاز. */
    public static Typeface font(Context c) {
        if (font == null) {
            try {
                font = Typeface.createFromAsset(c.getAssets(), "fonts/AmiriQuran-Regular.ttf");
            } catch (Throwable t) {
                font = Typeface.SERIF;
            }
        }
        return font;
    }

    /** بداية كل صفحة: {سورة, آية}. */
    public static synchronized int[][] starts(Context c) {
        if (starts != null) return starts;
        List<int[]> out = new ArrayList<>(PAGES);
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(
                    c.getAssets().open("quran/pages.txt"), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] p = line.split(":");
                out.add(new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1])});
            }
            r.close();
        } catch (Throwable ignored) {
        }
        starts = out.toArray(new int[0][]);
        return starts;
    }

    /** رقم الصفحة اللي فيها الآية دي (١..٦٠٤). */
    public static int pageOf(Context c, int surah, int ayah) {
        int[][] st = starts(c);
        int page = 1;
        for (int i = 0; i < st.length; i++) {
            int s = st[i][0], a = st[i][1];
            if (surah > s || (surah == s && ayah >= a)) page = i + 1;
            else break;
        }
        return page;
    }

    /** آيات صفحة كاملة بالترتيب: {سورة, آية}. */
    public static List<int[]> pageAyahs(Context c, int page) {
        List<int[]> out = new ArrayList<>();
        int[][] st = starts(c);
        if (page < 1 || page > st.length) return out;
        int[] from = st[page - 1];
        int[] to = page < st.length ? st[page] : null;
        int surah = from[0], ayah = from[1];
        int guard = 0;
        while (guard++ < 400) {
            if (to != null && (surah > to[0] || (surah == to[0] && ayah >= to[1]))) break;
            out.add(new int[]{surah, ayah});
            int count = ayat(c, surah);
            if (count <= 0) break;
            ayah++;
            if (ayah > count) {
                surah++;
                ayah = 1;
                if (surah > Quran.SURAH_COUNT) break;
            }
        }
        return out;
    }

    private static int ayat(Context c, int surah) {
        Quran.Surah s = Quran.surah(c, surah);
        return s == null ? 0 : s.ayat;
    }

    /** نص سورة كاملة آية آية، محفوظ بعد أول قراءة. */
    public static synchronized String[] surahAyahs(Context c, int surah) {
        String[] cached = SURAH_TEXT.get(surah);
        if (cached != null) return cached;
        List<String> out = new ArrayList<>();
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(
                    c.getAssets().open(String.format(java.util.Locale.US, "quran/%03d.txt", surah)), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.trim().isEmpty()) out.add(line);
            }
            r.close();
        } catch (Throwable ignored) {
        }
        String[] arr = out.toArray(new String[0]);
        SURAH_TEXT.put(surah, arr);
        return arr;
    }

    public static String ayahText(Context c, int surah, int ayah) {
        String[] all = surahAyahs(c, surah);
        if (ayah < 1 || ayah > all.length) return "";
        return all[ayah - 1];
    }
}

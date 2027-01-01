package com.mn3mpea.salah;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * نص القرآن كامل (١١٤ سورة، ٦٢٣٦ آية) محفوظ داخل التطبيق في assets/quran.
 * النص من مشروع تنزيل (Tanzil Project) برخصة CC BY 3.0، منسوخ كما هو بدون تغيير،
 * والcredit واللينك في شاشة «المصادر والتراخيص». عدد الآيات اتطابق مع surahs.txt.
 */
public final class Quran {

    public static final int SURAH_COUNT = 114;
    public static final int AYAH_COUNT = 6236;

    public static final class Surah {
        public final int number;
        public final String name;
        public final int ayat;
        public final String place;

        Surah(int number, String name, int ayat, String place) {
            this.number = number;
            this.name = name;
            this.ayat = ayat;
            this.place = place;
        }
    }

    private static List<Surah> surahs;

    public static synchronized List<Surah> surahs(Context c) {
        if (surahs != null) return surahs;
        List<Surah> out = new ArrayList<>(SURAH_COUNT);
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(
                    c.getAssets().open("quran/surahs.txt"), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] p = line.split("\\|");
                out.add(new Surah(Integer.parseInt(p[0]), p[1], Integer.parseInt(p[2]), p[3]));
            }
            r.close();
        } catch (Exception ignored) {
        }
        surahs = out;
        return out;
    }

    public static Surah surah(Context c, int number) {
        List<Surah> all = surahs(c);
        for (Surah s : all) {
            if (s.number == number) return s;
        }
        return all.get(0);
    }

    /** آيات سورة واحدة بالترتيب، من غير البسملة (بتتكتب لوحدها فوق). */
    public static String[] ayat(Context c, int number) {
        List<String> out = new ArrayList<>();
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(
                    c.getAssets().open(String.format(Locale.US, "quran/%03d.txt", number)), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.trim().isEmpty()) out.add(line.trim());
            }
            r.close();
        } catch (Exception ignored) {
        }
        return out.toArray(new String[0]);
    }

    /** نفس الآيات لكن بنص التجويد الموسوم من النسخة المنشورة. */
    public static String[] tajweedAyat(Context c, int number) {
        List<String> out = new ArrayList<>();
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(
                    c.getAssets().open(String.format(Locale.US, "quran_tajweed/%03d.txt", number)), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.trim().isEmpty()) out.add(line.trim());
            }
            r.close();
        } catch (Exception ignored) {
        }
        return out.toArray(new String[0]);
    }

    /** البسملة مكتوبة زي ما هي في أول آية من الفاتحة، مش مكتوبة بإيد. */
    public static String bismillah(Context c) {
        String[] f = ayat(c, 1);
        return f.length > 0 ? f[0] : "";
    }

    public static boolean hasBismillah(int surah) {
        return surah != 1 && surah != 9;
    }

    private static final char[] AR = {'٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩'};

    public static String arabicNum(int n) {
        return arabicNum(String.valueOf(n));
    }

    public static String arabicNum(String d) {
        StringBuilder b = new StringBuilder(d.length());
        for (int i = 0; i < d.length(); i++) {
            char ch = d.charAt(i);
            if (ch >= '0' && ch <= '9') b.append(AR[ch - '0']);
            else b.append(ch);
        }
        return b.toString();
    }
}

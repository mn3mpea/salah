package com.mn3mpea.salah;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * أذكار الصباح والمساء: النص والتكرار والمصدر زي ما هم من مجموعة منشورة
 * (open-azkar بترخيص CC0، ومبنيّة على حصن المسلم)، مش مكتوبين بإيد.
 * وبيحفظ عدّاد كل ذكر بيومه، عشان لو قفل التطبيق يكمّل من مكانه.
 */
public final class Adhkar {

    public static final String MORNING = "morning";
    public static final String EVENING = "evening";

    public static final class Item {
        public final String section, text, source;
        public final int count;

        Item(String section, String text, int count, String source) {
            this.section = section;
            this.text = text;
            this.count = count;
            this.source = source;
        }
    }

    private static List<Item> items;

    public static synchronized List<Item> all(Context c) {
        if (items != null) return items;
        List<Item> out = new ArrayList<>();
        try {
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(
                    c.getAssets().open("adhkar.json"), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            JSONArray arr = new JSONArray(sb.toString());
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Item(o.optString("s"), o.optString("t"),
                        Math.max(1, o.optInt("c", 1)), o.optString("r")));
            }
        } catch (Exception ignored) {
        }
        items = out;
        return out;
    }

    public static List<Item> set(Context c, String section) {
        List<Item> out = new ArrayList<>();
        for (Item i : all(c)) if (i.section.equals(section)) out.add(i);
        return out;
    }

    public static String name(String section) {
        return EVENING.equals(section) ? "أذكار المساء" : "أذكار الصباح";
    }

    public static String window(String section) {
        return EVENING.equals(section) ? "من العصر لحد الفجر" : "من الفجر لحد العصر";
    }

    /** النهارده بصيغة yyyy-MM-dd بميعاد الجهاز. */
    public static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    /** المجموعة اللي وقتها دلوقتي: الصباح من الفجر للعصر، والمساء من العصر للفجر. */
    public static String currentSet(Context c) {
        try {
            SharedPreferences p = c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE);
            int city = p.getInt("city", 0);
            if (city >= Cities.NAMES.length) city = 0;
            int method = p.getInt("method", 0);
            double lat = Cities.LAT[city], lng = Cities.LNG[city];
            if (city < 0) {
                lat = p.getFloat("lat", (float) Cities.LAT[0]);
                lng = p.getFloat("lng", (float) Cities.LNG[0]);
            }
            Calendar now = Calendar.getInstance();
            double tz = TimeZone.getDefault().getOffset(now.getTimeInMillis()) / 3600000.0;
            double[] t = PrayerTimes.times(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1,
                    now.get(Calendar.DAY_OF_MONTH), lat, lng, tz, method);
            double cur = now.get(Calendar.HOUR_OF_DAY) + now.get(Calendar.MINUTE) / 60.0;
            double fajr = t[PrayerTimes.FAJR], asr = t[PrayerTimes.ASR];
            if (!Double.isNaN(fajr) && !Double.isNaN(asr) && cur >= fajr && cur < asr) return MORNING;
            return EVENING;
        } catch (Throwable ignored) {
            return MORNING;
        }
    }

    private static String key(String section) {
        return "adh_" + today() + "_" + section;
    }

    /** عدّاد كل ذكر في المجموعة النهارده. */
    public static int[] counts(Context c, String section) {
        List<Item> list = set(c, section);
        int[] out = new int[list.size()];
        String raw = c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).getString(key(section), "");
        if (raw == null || raw.isEmpty()) return out;
        String[] parts = raw.split(",");
        for (int i = 0; i < out.length && i < parts.length; i++) {
            try {
                out[i] = Math.max(0, Math.min(list.get(i).count, Integer.parseInt(parts[i].trim())));
            } catch (Throwable ignored) {
            }
        }
        return out;
    }

    public static void save(Context c, String section, int[] counts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < counts.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(counts[i]);
        }
        c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).edit()
                .putString(key(section), sb.toString()).apply();
    }

    public static void reset(Context c, String section) {
        c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).edit().remove(key(section)).apply();
    }

    /** أول ذكر لسه مخلصش، أو آخر واحد لو كله خلص. */
    public static int firstUnfinished(Context c, String section) {
        int[] counts = counts(c, section);
        List<Item> list = set(c, section);
        for (int i = 0; i < list.size(); i++) {
            if (counts[i] < list.get(i).count) return i;
        }
        return Math.max(0, list.size() - 1);
    }

    public static int doneCount(Context c, String section) {
        int[] counts = counts(c, section);
        List<Item> list = set(c, section);
        int n = 0;
        for (int i = 0; i < list.size(); i++) if (counts[i] >= list.get(i).count) n++;
        return n;
    }

    public static boolean finished(Context c, String section) {
        List<Item> list = set(c, section);
        return !list.isEmpty() && doneCount(c, section) >= list.size();
    }

    /** سطر قصير للصفحة الرئيسية: «أذكار الصباح · ٧ من ٢٥». */
    public static String line(Context c, String section) {
        List<Item> list = set(c, section);
        if (list.isEmpty()) return "";
        int done = doneCount(c, section);
        if (done >= list.size()) return name(section) + " · خلصتها ✓";
        return name(section) + " · " + Quran.arabicNum(done) + " من " + Quran.arabicNum(list.size());
    }
}

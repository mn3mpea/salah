package com.mn3mpea.salah;

import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** تلاوة السور: بث من الإنترنت، أو تنزيل السورة مرة واحدة وسماعها بعد كده بدون نت. */
public final class Audio {

    public static final class Reciter {
        public final String id, name, base, surahs;

        Reciter(String id, String name, String base, String surahs) {
            this.id = id;
            this.name = name;
            this.base = base;
            this.surahs = surahs;
        }
    }

    private static List<Reciter> reciters;

    public static synchronized List<Reciter> reciters(Context c) {
        if (reciters != null) return reciters;
        List<Reciter> out = new ArrayList<>();
        try {
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(
                    c.getAssets().open("reciters.json"), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            JSONArray arr = new JSONObject(sb.toString()).getJSONArray("reciters");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Reciter(o.getString("id"), o.getString("name"), o.getString("base"),
                        o.optString("surahs", "")));
            }
        } catch (Exception ignored) {
        }
        reciters = out;
        return out;
    }

    public static Reciter current(Context c) {
        List<Reciter> all = reciters(c);
        if (all.isEmpty()) return null;
        String id = c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).getString("reciter", all.get(0).id);
        for (Reciter r : all) {
            if (r.id.equals(id)) return r;
        }
        return all.get(0);
    }

    public static void setCurrent(Context c, Reciter r) {
        c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).edit().putString("reciter", r.id).apply();
    }

    /** القارئ ده مسجّل السورة دي ولا لأ (بعض القراء عندهم جزء من المصحف بس). */
    public static boolean has(Reciter r, int surah) {
        if (r == null) return false;
        if (r.surahs == null || r.surahs.isEmpty()) return true;
        for (String s : r.surahs.split(",")) {
            if (s.trim().equals(String.valueOf(surah))) return true;
        }
        return false;
    }

    public static String url(Reciter r, int surah) {
        return r.base + String.format(Locale.US, "%03d", surah) + ".mp3";
    }

    public static File localFile(Context c, Reciter r, int surah) {
        File dir = c.getExternalFilesDir(null);
        if (dir == null) dir = c.getFilesDir();
        return new File(dir, r.id + "_" + String.format(Locale.US, "%03d", surah) + ".mp3");
    }

    /** ينزّل السورة ويحفظها على التليفون. */
    public static void download(Context c, Reciter r, int surah, String title) {
        try {
            DownloadManager dm = (DownloadManager) c.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) return;
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url(r, surah)));
            File f = localFile(c, r, surah);
            if (f.exists()) f.delete();
            req.setTitle(title);
            req.setDescription(r.name);
            req.setDestinationInExternalFilesDir(c, Environment.DIRECTORY_MUSIC, f.getName());
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            dm.enqueue(req);
        } catch (Throwable ignored) {
        }
    }
}

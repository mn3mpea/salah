package com.mn3mpea.salah;

import android.content.Context;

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

    /** عنوان ملف الآية الواحدة من everyayah (تلاوة آية آية). */
    public static String ayahUrl(Reciter r, int surah, int ayah) {
        String folder = everyayah(r == null ? "" : r.id);
        if (folder == null) return null;
        return "https://everyayah.com/data/" + folder + "/"
                + String.format(Locale.US, "%03d%03d", surah, ayah) + ".mp3";
    }

    public static boolean hasAyahAudio(Reciter r) {
        return r != null && everyayah(r.id) != null;
    }

    private static String everyayah(String id) {
        if ("minshawi".equals(id)) return "Minshawy_Murattal_128kbps";
        if ("abdulbasit".equals(id)) return "Abdul_Basit_Murattal_192kbps";
        if ("husary".equals(id)) return "Husary_128kbps";
        if ("alafasy".equals(id)) return "Alafasy_128kbps";
        if ("yasser".equals(id)) return "Yasser_Ad-Dussary_128kbps";
        if ("sudais".equals(id)) return "Abdurrahmaan_As-Sudais_192kbps";
        if ("shuraim".equals(id)) return "Saood_ash-Shuraym_128kbps";
        if ("ayyub".equals(id)) return "Muhammad_Ayyoub_128kbps";
        return null;
    }

    public static String url(Reciter r, int surah) {
        return r.base + String.format(Locale.US, "%03d", surah) + ".mp3";
    }


    /** جزء عم (٧٨..١١٤) بصوت العفاسي محفوظ جوّه التطبيق، بيشتغل من غير نت. */
    public static boolean juzBundled(Reciter r, int surah) {
        return r != null && "alafasy".equals(r.id) && surah >= 78 && surah <= 114;
    }

    public static String juzAsset(int surah) {
        return "juz_amma/" + String.format(Locale.US, "%03d", surah) + ".m4a";
    }

    public static File localFile(Context c, Reciter r, int surah) {
        // جوه التطبيق نفسه (مش على الميموري بره) عشان السورة تتخزن في البرنامج
        File dir = new File(c.getFilesDir(), "surahs");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, r.id + "_" + String.format(Locale.US, "%03d", surah) + ".mp3");
    }


    /** القارئ اللي ينفع ينزّل بدون نت (قارئ واحد بس، والباقي بث). */
    public static boolean offlineReciter(Reciter r) {
        return r != null && "alafasy".equals(r.id);
    }

    /** حجم السورة على السيرفر بالبايت، أو -1 لو مش معروف. */
    public static long remoteSize(Reciter r, int surah) {
        if (r == null) return -1;
        java.net.HttpURLConnection conn = null;
        try {
            java.net.URL u = new java.net.URL(url(r, surah));
            conn = (java.net.HttpURLConnection) u.openConnection();
            conn.setRequestMethod("HEAD");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);
            long n = conn.getContentLengthLong();
            return n > 0 ? n : -1;
        } catch (Throwable t) {
            return -1;
        } finally {
            try {
                if (conn != null) conn.disconnect();
            } catch (Throwable ignored) {
            }
        }
    }

    public static java.io.File[] storedFiles(Context c) {
        java.io.File dir = new java.io.File(c.getFilesDir(), "surahs");
        java.io.File[] all = dir.listFiles();
        if (all == null) return new java.io.File[0];
        java.util.List<java.io.File> out = new java.util.ArrayList<>();
        for (java.io.File f : all) {
            if (f.isFile() && f.getName().endsWith(".mp3")) out.add(f);
        }
        return out.toArray(new java.io.File[0]);
    }

    public static int storedCount(Context c) {
        return storedFiles(c).length;
    }

    public static long storedBytes(Context c) {
        long t = 0;
        for (java.io.File f : storedFiles(c)) t += f.length();
        return t;
    }

    public static void clearAll(Context c) {
        for (java.io.File f : storedFiles(c)) {
            try {
                f.delete();
            } catch (Throwable ignored) {
            }
        }
    }

    /** حجم مقروء بالعربي: ١٢٫٣ ميجا. */
    public static String sizeLabel(long bytes) {
        if (bytes <= 0) return "؟";
        double mb = bytes / 1048576.0;
        String txt;
        if (mb < 1) txt = String.format(Locale.US, "%.0f كيلو", bytes / 1024.0);
        else if (mb < 100) txt = String.format(Locale.US, "%.1f", mb).replace('.', '٫') + " ميجا";
        else txt = String.format(Locale.US, "%.0f", mb) + " ميجا";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < txt.length(); i++) {
            char ch = txt.charAt(i);
            if (ch >= '0' && ch <= '9') sb.append((char) ('\u0660' + (ch - '0')));
            else sb.append(ch);
        }
        return sb.toString();
    }

    /** ينزّل السورة ويحفظها جوه التطبيق. */
    public static void download(final Context c, final Reciter r, final int surah, final String title) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                java.io.InputStream in = null;
                java.io.OutputStream out = null;
                try {
                    java.net.URL u = new java.net.URL(url(r, surah));
                    java.net.HttpURLConnection conn = (java.net.HttpURLConnection) u.openConnection();
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(60000);
                    in = conn.getInputStream();
                    File f = localFile(c, r, surah);
                    File tmp = new File(f.getAbsolutePath() + ".part");
                    out = new java.io.FileOutputStream(tmp);
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    out.close();
                    out = null;
                    if (f.exists()) f.delete();
                    tmp.renameTo(f);
                } catch (Throwable ignored) {
                } finally {
                    try {
                        if (in != null) in.close();
                    } catch (Throwable ignored) {
                    }
                    try {
                        if (out != null) out.close();
                    } catch (Throwable ignored) {
                    }
                }
            }
        }).start();
    }

    /** نفس التنزيل بس بيبلّغ بالنتيجة. */
    public static void download(final Context c, final Reciter r, final int surah, final Cb cb) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean ok = false;
                java.io.InputStream in = null;
                java.io.OutputStream out = null;
                try {
                    java.net.URL u = new java.net.URL(url(r, surah));
                    java.net.HttpURLConnection conn = (java.net.HttpURLConnection) u.openConnection();
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(120000);
                    in = conn.getInputStream();
                    File f = localFile(c, r, surah);
                    File tmp = new File(f.getAbsolutePath() + ".part");
                    out = new java.io.FileOutputStream(tmp);
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    out.close();
                    out = null;
                    if (f.exists()) f.delete();
                    ok = tmp.renameTo(f);
                } catch (Throwable ignored) {
                } finally {
                    try {
                        if (in != null) in.close();
                    } catch (Throwable ignored) {
                    }
                    try {
                        if (out != null) out.close();
                    } catch (Throwable ignored) {
                    }
                }
                if (cb != null) cb.onDone(ok);
            }
        }).start();
    }

    public interface Cb {
        void onDone(boolean ok);
    }
}

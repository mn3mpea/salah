package com.mn3mpea.salah;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * بيبص على آخر نسخة منشورة ويقارنها باللي على التليفون.
 * المقارنة برقم النسخة (versionCode) مش بالاسم، والقراءة من ملف version.json الصغير
 * اللي بينزل مع كل إصدار، عشان الأرقام تبقى مضبوطة ومفيش حد على الـ API.
 */
public final class Update {

    public static final String PAGE = "https://github.com/mn3mpea/salah/releases/latest";
    public static final String META = "https://github.com/mn3mpea/salah/releases/latest/download/version.json";
    public static final String APK = "https://github.com/mn3mpea/salah/releases/latest/download/app-debug.apk";

    /** مش بيسأل أكتر من مرة كل يوم. */
    private static final long DAY_MS = 24L * 60L * 60L * 1000L;

    public static final class Info {
        public final int code;
        public final String version;
        public final long size;

        Info(int code, String version, long size) {
            this.code = code;
            this.version = version;
            this.size = size;
        }
    }

    public interface Callback {
        /** info = null يعني مفيش نسخة أحدث، أو مفيش نت، أو حصل خطأ. */
        void onDone(Info info);
    }

    public static int installedCode(Context c) {
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return p.versionCode;
        } catch (Throwable t) {
            return 0;
        }
    }

    public static void check(final Context c, final boolean manual, final Callback cb) {
        final Handler ui = new Handler(Looper.getMainLooper());
        long last = c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).getLong("upd_checked", 0);
        if (!manual && System.currentTimeMillis() - last < DAY_MS) {
            ui.post(new Runnable() {
                @Override
                public void run() {
                    cb.onDone(null);
                }
            });
            return;
        }
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                Info found = null;
                try {
                    JSONObject o = get(META);
                    if (o == null) o = get("https://api.github.com/repos/mn3mpea/salah/releases/latest");
                    int code = o == null ? 0 : o.optInt("versionCode", 0);
                    String name = o == null ? "" : o.optString("versionName", "");
                    long size = o == null ? 0 : o.optLong("size", 0);
                    if (code > installedCode(c)) found = new Info(code, name, size);
                } catch (Throwable ignored) {
                }
                c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).edit()
                        .putLong("upd_checked", System.currentTimeMillis()).apply();
                final Info result = found;
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        cb.onDone(result);
                    }
                });
            }
        });
        t.setDaemon(true);
        t.start();
    }

    private static JSONObject get(String url) {
        HttpURLConnection u = null;
        try {
            u = (HttpURLConnection) new URL(url).openConnection();
            u.setConnectTimeout(4000);
            u.setReadTimeout(4000);
            u.setRequestProperty("Accept", "application/vnd.github+json");
            u.setRequestProperty("User-Agent", "salah-app");
            if (u.getResponseCode() != 200) return null;
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(u.getInputStream(), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            return new JSONObject(sb.toString());
        } catch (Throwable t) {
            return null;
        } finally {
            if (u != null) u.disconnect();
        }
    }
}

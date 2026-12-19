package com.mn3mpea.salah;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * بيبص على آخر نسخة منشورة على GitHub ويقارنها بالنسخة اللي على التليفون.
 * مش بينزّل ولا بيثبّت حاجة لوحده — بيفتح صفحة التنزيل بس.
 */
public final class Update {

    public static final String PAGE = "https://github.com/mn3mpea/salah/releases/latest";
    private static final String API = "https://api.github.com/repos/mn3mpea/salah/releases/latest";

    public static final class Info {
        public final String version;
        public final String notes;

        Info(String version, String notes) {
            this.version = version;
            this.notes = notes;
        }
    }

    public interface Callback {
        /** info = null يعني مفيش نسخة أحدث، أو مفيش نت، أو حصل خطأ. */
        void onDone(Info info);
    }

    public static void check(final Context c, final Callback cb) {
        final String current = Ping.versionName(c);
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                Info found = null;
                HttpURLConnection u = null;
                try {
                    u = (HttpURLConnection) new URL(API).openConnection();
                    u.setConnectTimeout(3000);
                    u.setReadTimeout(3000);
                    u.setRequestProperty("Accept", "application/vnd.github+json");
                    u.setRequestProperty("User-Agent", "salah-app");
                    if (u.getResponseCode() == 200) {
                        StringBuilder sb = new StringBuilder();
                        BufferedReader r = new BufferedReader(new InputStreamReader(u.getInputStream(), "UTF-8"));
                        String line;
                        while ((line = r.readLine()) != null) sb.append(line);
                        r.close();
                        JSONObject o = new JSONObject(sb.toString());
                        String body = o.optString("body", "");
                        Matcher m = Pattern.compile("الإصدار\\s*([0-9][0-9.]*)").matcher(body);
                        if (m.find() && newer(m.group(1), current)) {
                            found = new Info(m.group(1), notes(body));
                        }
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (u != null) u.disconnect();
                }
                final Info result = found;
                new Handler(Looper.getMainLooper()).post(new Runnable() {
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

    private static boolean newer(String remote, String local) {
        int[] a = parts(remote);
        int[] b = parts(local);
        int n = Math.max(a.length, b.length);
        for (int i = 0; i < n; i++) {
            int x = i < a.length ? a[i] : 0;
            int y = i < b.length ? b[i] : 0;
            if (x != y) return x > y;
        }
        return false;
    }

    private static int[] parts(String v) {
        String[] s = String.valueOf(v).split("\\.");
        int[] out = new int[s.length];
        for (int i = 0; i < s.length; i++) {
            try {
                out[i] = Integer.parseInt(s[i].replaceAll("[^0-9]", ""));
            } catch (Exception e) {
                out[i] = 0;
            }
        }
        return out;
    }

    /** يشيل سطر «الإصدار» من الملاحظات ويسيب قائمة الجديد بس. */
    private static String notes(String body) {
        StringBuilder out = new StringBuilder();
        for (String line : body.split("\n")) {
            String l = line.trim();
            if (l.isEmpty()) continue;
            if (l.matches("^الإصدار\\s*[0-9][0-9.]*$")) continue;
            if (out.length() > 0) out.append("\n");
            out.append(l);
            if (out.length() > 600) break;
        }
        return out.toString();
    }
}

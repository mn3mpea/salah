package com.mn3mpea.salah;

import android.app.Activity;
import android.content.Context;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;

/**
 * التفسير الميسر — بيتحمّل وقت الحاجة من Quran.com API ومش محفوظ جوه التطبيق.
 * بيانات Quran.com بتتعرض في التطبيق بإذن شروطهم، وبالcredit المطلوب في شاشة المصادر.
 */
public final class Tafsir {

    public static final String EDITION = "التفسير الميسر — Quran.com";

    public interface Cb {
        void onText(String text, boolean offline);
    }

    private static final HashMap<String, String> cache = new HashMap<>();

    public static void fetch(final Activity a, final int surah, final int ayah, final Cb cb) {
        final String key = surah + ":" + ayah;
        synchronized (cache) {
            String hit = cache.get(key);
            if (hit != null) {
                cb.onText(hit, false);
                return;
            }
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                String out = null;
                try {
                    URL u = new URL("https://api.quran.com/api/v4/tafsirs/16/by_ayah/" + key);
                    HttpURLConnection conn = (HttpURLConnection) u.openConnection();
                    conn.setConnectTimeout(8000);
                    conn.setReadTimeout(12000);
                    InputStream in = conn.getInputStream();
                    BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                    r.close();
                    String raw = new JSONObject(sb.toString()).getJSONObject("tafsir").getString("text");
                    out = android.text.Html.fromHtml(raw, android.text.Html.FROM_HTML_MODE_LEGACY)
                            .toString().replace("\n\n", "\n").trim();
                    if (!out.isEmpty()) {
                        synchronized (cache) {
                            cache.put(key, out);
                        }
                    }
                } catch (Throwable ignored) {
                }
                final String res = out;
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        cb.onText(res, res == null);
                    }
                });
            }
        }).start();
    }
}

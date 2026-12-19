package com.mn3mpea.salah;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.UUID;

/**
 * عدّاد استخدام بسيط: بيبعت مرة واحدة كل ما التطبيق يتفتح — معرّف عشوائي للتثبيت
 * وإصدار التطبيق وبس. مفيش أي بيانات شخصية. لو مفيش نت أو الطلب اتأخر أو فشل،
 * بيتساب على طول ومفيش أي حاجة في التطبيق بتستناه.
 */
public final class Ping {

    private static final String ENDPOINT = "https://salah-counter.mn3m.workers.dev/ping";

    public static void open(final Context c) {
        final String id = installId(c);
        final String ver = versionName(c);
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection u = null;
                try {
                    u = (HttpURLConnection) new URL(ENDPOINT).openConnection();
                    u.setConnectTimeout(2500);
                    u.setReadTimeout(2500);
                    u.setRequestMethod("POST");
                    u.setDoOutput(true);
                    u.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                    String body = "{\"id\":\"" + id + "\",\"ver\":\"" + ver + "\"}";
                    OutputStream os = u.getOutputStream();
                    os.write(body.getBytes("UTF-8"));
                    os.flush();
                    os.close();
                    u.getResponseCode();
                } catch (Throwable ignored) {
                } finally {
                    if (u != null) u.disconnect();
                }
            }
        });
        t.setDaemon(true);
        t.start();
    }

    private static String installId(Context c) {
        SharedPreferences p = c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE);
        String id = p.getString("install_id", null);
        if (id == null) {
            id = UUID.randomUUID().toString();
            p.edit().putString("install_id", id).apply();
        }
        return id;
    }

    public static String versionName(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }
}

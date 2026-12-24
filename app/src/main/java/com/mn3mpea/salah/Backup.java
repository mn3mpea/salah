package com.mn3mpea.salah;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/** نسخة احتياطية اختيارية في حساب جوجل: تقدم الختمة والإعدادات، في مجلد التطبيق الخاص على درايف. */
public final class Backup {

    public interface Cb {
        void onDone(boolean ok, String message);
    }

    private static final String NAME = "salah-backup.json";
    private static final String FILES = "https://www.googleapis.com/drive/v3/files";
    private static final String UPLOAD = "https://www.googleapis.com/upload/drive/v3/files";

    private Backup() {
    }

    public static String exportJson(Context c) {
        JSONObject o = new JSONObject();
        try {
            o.put("app", "salah");
            o.put("v", 1);
            o.put("saved_at", System.currentTimeMillis());
            JSONObject p = new JSONObject();
            for (Map.Entry<String, ?> e : c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE).getAll().entrySet()) {
                String k = e.getKey();
                if (k.startsWith("g_")) continue;
                Object v = e.getValue();
                if (v instanceof Boolean) p.put(k, (Boolean) v);
                else if (v instanceof Integer) p.put(k, (Integer) v);
                else if (v instanceof Long) p.put(k, (Long) v);
                else if (v instanceof Float) p.put(k, (Float) v);
                else if (v instanceof String) p.put(k, (String) v);
            }
            o.put("prefs", p);
        } catch (Throwable ignored) {
        }
        return o.toString();
    }

    public static boolean restore(Context c, String json) {
        try {
            JSONObject o = new JSONObject(json);
            JSONObject p = o.optJSONObject("prefs");
            if (p == null) return false;
            SharedPreferences sp = c.getSharedPreferences(Ui.PREFS, Context.MODE_PRIVATE);
            SharedPreferences.Editor e = sp.edit();
            for (Map.Entry<String, ?> entry : sp.getAll().entrySet()) {
                if (!entry.getKey().startsWith("g_")) e.remove(entry.getKey());
            }
            java.util.Iterator<String> it = p.keys();
            while (it.hasNext()) {
                String k = it.next();
                if (k.startsWith("g_")) continue;
                Object v = p.opt(k);
                if (v instanceof Boolean) e.putBoolean(k, (Boolean) v);
                else if (v instanceof Integer) e.putInt(k, (Integer) v);
                else if (v instanceof Long) e.putLong(k, (Long) v);
                else if (v instanceof Number) e.putFloat(k, ((Number) v).floatValue());
                else if (v != null) e.putString(k, String.valueOf(v));
            }
            e.apply();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void upload(final Context c, final Cb cb) {
        final Handler ui = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() {
            @Override
            public void run() {
                String token = GoogleAuth.token(c);
                if (token.isEmpty()) {
                    done(ui, cb, false, "محتاج تسجيل دخول بجوجل الأول");
                    return;
                }
                try {
                    String id = findId(token);
                    String json = exportJson(c);
                    boolean ok;
                    if (id == null) {
                        ok = !create(token, json).isEmpty();
                    } else {
                        ok = update(token, id, json);
                    }
                    if (ok) {
                        Account.setLastBackup(c, stamp());
                        done(ui, cb, true, "اتحفظت نسخة في حسابك");
                    } else {
                        done(ui, cb, false, "النسخة ماحصلتش، جرب تاني");
                    }
                } catch (Throwable t) {
                    done(ui, cb, false, "مشكلة في النت");
                }
            }
        }).start();
    }

    public static void download(final Context c, final Cb cb) {
        final Handler ui = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() {
            @Override
            public void run() {
                String token = GoogleAuth.token(c);
                if (token.isEmpty()) {
                    done(ui, cb, false, "محتاج تسجيل دخول بجوجل الأول");
                    return;
                }
                try {
                    String id = findId(token);
                    if (id == null) {
                        done(ui, cb, false, "مفيش نسخة محفوظة في حسابك");
                        return;
                    }
                    String json = get(token, FILES + "/" + id + "?alt=media");
                    if (json == null || !restore(c, json)) {
                        done(ui, cb, false, "النسخة مش مقروءة");
                        return;
                    }
                    Account.setLastBackup(c, stamp());
                    done(ui, cb, true, "اترجعت نسختك");
                } catch (Throwable t) {
                    done(ui, cb, false, "مشكلة في النت");
                }
            }
        }).start();
    }

    private static void done(Handler ui, final Cb cb, final boolean ok, final String msg) {
        ui.post(new Runnable() {
            @Override
            public void run() {
                cb.onDone(ok, msg);
            }
        });
    }

    private static String stamp() {
        return new SimpleDateFormat("d MMM h:mm a", new Locale("ar")).format(new Date());
    }

    private static String findId(String token) {
        try {
            String q = URLEncoder.encode("name='" + NAME + "'", "UTF-8");
            String url = FILES + "?spaces=appDataFolder&fields=" + URLEncoder.encode("files(id,modifiedTime)", "UTF-8")
                    + "&q=" + q;
            String txt = get(token, url);
            if (txt == null) return null;
            org.json.JSONArray files = new JSONObject(txt).optJSONArray("files");
            if (files == null || files.length() == 0) return null;
            return files.getJSONObject(0).optString("id", null);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String create(String token, String json) {
        try {
            String meta = "{\"name\":\"" + NAME + "\",\"parents\":[\"appDataFolder\"]}";
            String body = multipart(meta, json);
            HttpURLConnection h = (HttpURLConnection) new URL(UPLOAD + "?uploadType=multipart").openConnection();
            h.setRequestMethod("POST");
            h.setDoOutput(true);
            h.setConnectTimeout(20000);
            h.setReadTimeout(20000);
            h.setRequestProperty("Authorization", "Bearer " + token);
            h.setRequestProperty("Content-Type", "multipart/related; boundary=xxsalahxx");
            OutputStream os = h.getOutputStream();
            os.write(body.getBytes("UTF-8"));
            os.close();
            InputStream in = h.getResponseCode() >= 400 ? h.getErrorStream() : h.getInputStream();
            String txt = GoogleAuth.read(in);
            if (h.getResponseCode() >= 400) return "";
            return new JSONObject(txt).optString("id", "");
        } catch (Throwable t) {
            return "";
        }
    }

    private static boolean update(String token, String id, String json) {
        try {
            String body = multipart("{}", json);
            HttpURLConnection h = (HttpURLConnection) new URL(UPLOAD + "/" + id + "?uploadType=multipart").openConnection();
            h.setRequestMethod("POST");
            h.setDoOutput(true);
            h.setConnectTimeout(20000);
            h.setReadTimeout(20000);
            h.setRequestProperty("Authorization", "Bearer " + token);
            h.setRequestProperty("Content-Type", "multipart/related; boundary=xxsalahxx");
            OutputStream os = h.getOutputStream();
            os.write(body.getBytes("UTF-8"));
            os.close();
            InputStream in = h.getResponseCode() >= 400 ? h.getErrorStream() : h.getInputStream();
            GoogleAuth.read(in);
            return h.getResponseCode() < 400;
        } catch (Throwable t) {
            return false;
        }
    }

    private static String multipart(String meta, String json) {
        return "--xxsalahxx\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n" + meta
                + "\r\n--xxsalahxx\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n" + json
                + "\r\n--xxsalahxx--\r\n";
    }

    private static String get(String token, String url) {
        try {
            HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
            h.setConnectTimeout(20000);
            h.setReadTimeout(20000);
            h.setRequestProperty("Authorization", "Bearer " + token);
            InputStream in = h.getResponseCode() >= 400 ? h.getErrorStream() : h.getInputStream();
            String txt = GoogleAuth.read(in);
            if (h.getResponseCode() >= 400) return null;
            return txt;
        } catch (Throwable t) {
            return null;
        }
    }
}

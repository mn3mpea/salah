package com.mn3mpea.salah;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.security.SecureRandom;

/** تسجيل الدخول بجوجل (اختياري) بمسار OAuth من غير أي مكتبات زيادة: المتصفح يرجع على 127.0.0.1. */
public final class GoogleAuth {

    public interface Cb {
        void onDone(boolean ok, String message);
    }

    private static final String AUTH = "https://accounts.google.com/o/oauth2/v2/auth";
    private static final String TOKEN = "https://oauth2.googleapis.com/token";
    private static final String USERINFO = "https://www.googleapis.com/oauth2/v3/userinfo";
    private static final String SCOPE = "openid email profile https://www.googleapis.com/auth/drive.appdata";

    private GoogleAuth() {
    }

    public static boolean configured(Context c) {
        String id = c.getString(R.string.google_client_id).trim();
        return id.length() > 20 && id.endsWith(".apps.googleusercontent.com");
    }

    private static String clientId(Context c) {
        return c.getString(R.string.google_client_id).trim();
    }

    private static String clientSecret(Context c) {
        return c.getString(R.string.google_client_secret).trim();
    }

    public static void signIn(final Activity a, final Cb cb) {
        if (!configured(a)) {
            cb.onDone(false, "التسجيل بجوجل مش مفعّل في النسخة دي");
            return;
        }
        final Handler ui = new Handler(Looper.getMainLooper());
        final Context app = a.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                ServerSocket server = null;
                try {
                    server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
                    server.setSoTimeout(300000);
                    final String redirect = "http://127.0.0.1:" + server.getLocalPort();
                    final String state = rand(16);
                    final String verifier = rand(48);
                    final String challenge = b64(sha256(verifier));
                    String url = AUTH
                            + "?client_id=" + enc(clientId(app))
                            + "&redirect_uri=" + enc(redirect)
                            + "&response_type=code"
                            + "&scope=" + enc(SCOPE)
                            + "&state=" + enc(state)
                            + "&code_challenge=" + enc(challenge)
                            + "&code_challenge_method=S256"
                            + "&access_type=offline"
                            + "&prompt=consent";
                    final Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                app.startActivity(i);
                            } catch (Throwable ignored) {
                            }
                        }
                    });

                    Socket s = server.accept();
                    BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream(), "UTF-8"));
                    String line = r.readLine();
                    String target = "";
                    if (line != null) {
                        String[] parts = line.split(" ");
                        if (parts.length > 1) target = parts[1];
                    }
                    String code = param(target, "code");
                    String gotState = param(target, "state");
                    String err = param(target, "error");
                    reply(s);
                    try {
                        s.close();
                    } catch (Throwable ignored) {
                    }
                    if (err != null) {
                        ui.post(fail(cb, "اتلغى التسجيل"));
                        return;
                    }
                    if (code == null || gotState == null || !gotState.equals(state)) {
                        ui.post(fail(cb, "التسجيل مكملش"));
                        return;
                    }
                    JSONObject t = exchange(app, code, verifier, redirect);
                    if (t == null) {
                        ui.post(fail(cb, "جوجل مرجّعش توكن"));
                        return;
                    }
                    String access = t.optString("access_token", "");
                    String refresh = t.optString("refresh_token", "");
                    long exp = System.currentTimeMillis() + t.optLong("expires_in", 3500) * 1000L;
                    String[] who = userinfo(access);
                    if (who == null) {
                        ui.post(fail(cb, "مش عارفين نجيب بيانات الحساب"));
                        return;
                    }
                    Account.save(app, who[0], who[1], who[2], access, refresh, exp);
                    ui.post(ok(cb, "أهلاً يا " + who[2]));
                } catch (Throwable t) {
                    ui.post(fail(cb, "التسجيل مكملش: " + t.getClass().getSimpleName()));
                } finally {
                    try {
                        if (server != null) server.close();
                    } catch (Throwable ignored) {
                    }
                }
            }
        }).start();
    }

    private static Runnable fail(final Cb cb, final String msg) {
        return new Runnable() {
            @Override
            public void run() {
                cb.onDone(false, msg);
            }
        };
    }

    private static Runnable ok(final Cb cb, final String msg) {
        return new Runnable() {
            @Override
            public void run() {
                cb.onDone(true, msg);
            }
        };
    }

    /** توكن صالح للاستخدام، وبيجدده لو انتهى. بينده من ثريد خلفي. */
    public static String token(Context c) {
        String access = Account.access(c);
        long exp = Account.expiresAt(c);
        if (!access.isEmpty() && System.currentTimeMillis() < exp - 60000) return access;
        String refresh = Account.refresh(c);
        if (refresh.isEmpty()) return "";
        try {
            String body = "client_id=" + enc(clientId(c))
                    + "&client_secret=" + enc(clientSecret(c))
                    + "&refresh_token=" + enc(refresh)
                    + "&grant_type=refresh_token";
            JSONObject t = post(TOKEN, body);
            if (t == null) return "";
            String a = t.optString("access_token", "");
            if (a.isEmpty()) return "";
            long e = System.currentTimeMillis() + t.optLong("expires_in", 3500) * 1000L;
            Account.save(c, Account.email(c), Account.fullName(c), Account.givenName(c), a, "", e);
            return a;
        } catch (Throwable t) {
            return "";
        }
    }

    private static JSONObject exchange(Context c, String code, String verifier, String redirect) {
        try {
            String body = "code=" + enc(code)
                    + "&client_id=" + enc(clientId(c))
                    + "&client_secret=" + enc(clientSecret(c))
                    + "&redirect_uri=" + enc(redirect)
                    + "&grant_type=authorization_code"
                    + "&code_verifier=" + enc(verifier);
            return post(TOKEN, body);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String[] userinfo(String access) {
        try {
            URL u = new URL(USERINFO);
            HttpURLConnection h = (HttpURLConnection) u.openConnection();
            h.setRequestProperty("Authorization", "Bearer " + access);
            h.setConnectTimeout(15000);
            h.setReadTimeout(15000);
            String txt = read(h.getInputStream());
            JSONObject o = new JSONObject(txt);
            String email = o.optString("email", "");
            String name = o.optString("name", "");
            String given = o.optString("given_name", "");
            if (given.isEmpty() && !name.isEmpty()) {
                int i = name.indexOf(' ');
                given = i > 0 ? name.substring(0, i) : name;
            }
            if (email.isEmpty()) return null;
            return new String[]{email, name, given};
        } catch (Throwable t) {
            return null;
        }
    }

    static JSONObject post(String url, String body) {
        try {
            URL u = new URL(url);
            HttpURLConnection h = (HttpURLConnection) u.openConnection();
            h.setRequestMethod("POST");
            h.setDoOutput(true);
            h.setConnectTimeout(20000);
            h.setReadTimeout(20000);
            h.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
            OutputStream os = h.getOutputStream();
            os.write(body.getBytes("UTF-8"));
            os.close();
            InputStream in = h.getResponseCode() >= 400 ? h.getErrorStream() : h.getInputStream();
            String txt = read(in);
            if (txt == null || txt.trim().isEmpty()) return null;
            return new JSONObject(txt);
        } catch (Throwable t) {
            return null;
        }
    }

    static String read(InputStream in) {
        if (in == null) return "";
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            r.close();
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    private static void reply(Socket s) {
        try {
            String html = "<html><head><meta charset=\"utf-8\"></head><body style=\"font-family:sans-serif;"
                    + "text-align:center;padding-top:40px\"><h2>تم</h2><p>تقدر تقفل الصفحة وترجع للتطبيق.</p>"
                    + "</body></html>";
            byte[] body = html.getBytes("UTF-8");
            OutputStream os = s.getOutputStream();
            os.write(("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: "
                    + body.length + "\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
            os.write(body);
            os.flush();
        } catch (Throwable ignored) {
        }
    }

    private static String param(String target, String key) {
        try {
            int q = target.indexOf('?');
            if (q < 0) return null;
            String query = target.substring(q + 1);
            int hash = query.indexOf('#');
            if (hash >= 0) query = query.substring(0, hash);
            for (String pair : query.split("&")) {
                int eq = pair.indexOf('=');
                if (eq < 0) continue;
                if (pair.substring(0, eq).equals(key)) return URLDecoder.decode(pair.substring(eq + 1), "UTF-8");
            }
            return null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static String enc(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (Throwable t) {
            return s;
        }
    }

    private static String rand(int bytes) {
        byte[] b = new byte[bytes];
        new SecureRandom().nextBytes(b);
        return b64(b);
    }

    private static String b64(byte[] b) {
        return Base64.encodeToString(b, Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP);
    }

    private static byte[] sha256(String s) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8"));
        } catch (Throwable t) {
            return new byte[32];
        }
    }
}

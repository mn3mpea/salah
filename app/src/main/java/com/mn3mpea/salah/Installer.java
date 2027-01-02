package com.mn3mpea.salah;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * بينزّل نسخة التحديث جوه كاش التطبيق وبعدها بيسلّمها لنظام التركيب.
 * النظام هو اللي بيركّب فوق النسخة القديمة: مفيش مسح، ومفيش ضياع لبيانات.
 */
public final class Installer {

    public interface Cb {
        void onState(String message);
    }

    private Installer() {
    }

    public static void start(final Context c, final Cb cb) {
        final Handler ui = new Handler(Looper.getMainLooper());
        // لو النظام مش سامح للتطبيق يركّب، بنقولها في سطر واحد ونوديه الشاشة الصح
        if (android.os.Build.VERSION.SDK_INT >= 26 && !canInstall(c)) {
            cb.onState("لازم تسمح لسبحة بتركيب تطبيقات");
            ui.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        Intent i = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                android.net.Uri.parse("package:" + c.getPackageName()));
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        c.startActivity(i);
                    } catch (Throwable ignored) {
                    }
                }
            });
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                File apk = new File(c.getCacheDir(), "salah-update.apk");
                boolean ok = fetch(apk, Update.APK_SITE, ui, cb);
                if (!ok) ok = fetch(apk, Update.APK, ui, cb);
                if (!ok) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            cb.onState("التنزيل مكملش، جرب تاني");
                        }
                    });
                    return;
                }
                try {
                    install(c, apk);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            cb.onState("خلص التنزيل، كمّل التركيب من الشاشة اللي هتفتح");
                        }
                    });
                } catch (Throwable t) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            cb.onState("التنزيل مكملش، جرب تاني");
                        }
                    });
                }
            }
        }).start();
    }

    public static boolean canInstall(Context c) {
        try {
            return c.getPackageManager().canRequestPackageInstalls();
        } catch (Throwable t) {
            return true;
        }
    }

    /** بينزّل الملف من رابط واحد. بيرجع true لو نزل كامل وحجمه معقول. */
    private static boolean fetch(File apk, String url, Handler ui, Cb cb) {
        try {
            if (apk.exists()) apk.delete();
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(120000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "salah-app");
            int total = conn.getContentLength();
            if (conn.getResponseCode() != 200) return false;
            InputStream in = conn.getInputStream();
            OutputStream out = new FileOutputStream(apk);
            byte[] buf = new byte[32768];
            int n;
            long got = 0;
            int lastPct = -1;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                got += n;
                if (total > 0) {
                    final int pct = (int) (got * 100 / total);
                    if (lastPct < 0 || pct / 10 != lastPct / 10) {
                        lastPct = pct;
                        final String msg = "بينزّل " + pct + "%";
                        ui.post(new Runnable() {
                            @Override
                            public void run() {
                                cb.onState(msg);
                            }
                        });
                    }
                }
            }
            out.close();
            in.close();
            if (total > 0 && got != total) return false;
            return apk.length() >= 1000000;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void install(Context c, File apk) throws Exception {
        PackageInstaller pi = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(c.getPackageName());
        int id = pi.createSession(params);
        PackageInstaller.Session session = pi.openSession(id);
        try {
            OutputStream out = session.openWrite("salah.apk", 0, apk.length());
            InputStream in = new java.io.FileInputStream(apk);
            byte[] buf = new byte[32768];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            session.fsync(out);
            out.close();
            Intent done = new Intent(c, InstallReceiver.class).setAction(InstallReceiver.ACTION_STATUS);
            PendingIntent pending = PendingIntent.getBroadcast(c, id, done,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
            session.commit(pending.getIntentSender());
        } finally {
            session.close();
        }
    }
}

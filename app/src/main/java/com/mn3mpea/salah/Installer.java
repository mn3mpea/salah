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
        new Thread(new Runnable() {
            @Override
            public void run() {
                File apk = new File(c.getCacheDir(), "salah-update.apk");
                try {
                    if (apk.exists()) apk.delete();
                    HttpURLConnection conn = (HttpURLConnection) new URL(Update.APK).openConnection();
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(120000);
                    conn.setInstanceFollowRedirects(true);
                    conn.setRequestProperty("User-Agent", "salah-app");
                    int total = conn.getContentLength();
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
                    if (apk.length() < 1000000) {
                        ui.post(new Runnable() {
                            @Override
                            public void run() {
                                cb.onState("التنزيل مكملش، جرب تاني");
                            }
                        });
                        return;
                    }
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

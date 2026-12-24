package com.mn3mpea.salah;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * صور صفحات المصحف المدني (٦٠٤ صفحة) من مجموعة QuranHub المرفوعة تحت Unlicense،
 * وصفحات مصحف مجمع الملك فهد. بتتحمّل وقت الحاجة وبتتخزن جوه التطبيق، فالصفحة
 * اللي اتفتحت مرة بتفضل تشتغل بدون نت.
 */
public final class Pages {

    private static final String BASE =
            "https://raw.githubusercontent.com/QuranHub/quran-pages-images/main/kfgqpc/hafs-wasat/";

    public interface Cb {
        void onPage(int page, Bitmap bmp);
    }

    private Pages() {
    }

    public static File cached(Context c, int page) {
        File dir = new File(c.getFilesDir(), "pages");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, page + ".jpg");
    }

    public static void load(final Context c, final int page, final Cb cb) {
        final Handler ui = new Handler(Looper.getMainLooper());
        File f = cached(c, page);
        if (f.exists()) {
            Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath());
            if (b != null) {
                cb.onPage(page, b);
                return;
            }
            f.delete();
        }
        // النسخة الخفيفة جوّه التطبيق: شغالة بدون نت من أول لحظة
        try {
            java.io.InputStream in = c.getAssets().open("quran_pages/" + page + ".jpg");
            Bitmap b = BitmapFactory.decodeStream(in);
            in.close();
            if (b != null) {
                cb.onPage(page, b);
                return;
            }
        } catch (Throwable ignored) {
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                Bitmap bmp = null;
                InputStream in = null;
                FileOutputStream out = null;
                try {
                    URL u = new URL(BASE + page + ".jpg");
                    HttpURLConnection conn = (HttpURLConnection) u.openConnection();
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(30000);
                    in = conn.getInputStream();
                    File f = cached(c, page);
                    File tmp = new File(f.getAbsolutePath() + ".part");
                    out = new FileOutputStream(tmp);
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    out.close();
                    out = null;
                    if (f.exists()) f.delete();
                    tmp.renameTo(f);
                    bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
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
                final Bitmap result = bmp;
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        cb.onPage(page, result);
                    }
                });
            }
        }).start();
    }
}

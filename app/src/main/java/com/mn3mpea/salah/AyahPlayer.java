package com.mn3mpea.salah;

import android.media.MediaPlayer;

/** تلاوة آية آية: بيشغّل آية، ولما تخلص بيكمّل اللي بعدها، وبيعلّم على الآية اللي بتتقرا. */
public final class AyahPlayer {

    public interface Cb {
        void onAyah(int ayah, boolean playing);
    }

    private static MediaPlayer mp;
    private static Audio.Reciter reciter;
    private static int surah, ayah, last;
    private static Cb cb;

    private AyahPlayer() {
    }

    public static void start(Audio.Reciter r, int surahNo, int fromAyah, int lastAyah, Cb callback) {
        stop();
        reciter = r;
        surah = surahNo;
        ayah = fromAyah;
        last = lastAyah;
        cb = callback;
        play();
    }

    private static void play() {
        String url = Audio.ayahUrl(reciter, surah, ayah);
        if (url == null) {
            if (cb != null) cb.onAyah(ayah, false);
            return;
        }
        try {
            mp = new MediaPlayer();
            mp.setDataSource(url);
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer mediaPlayer) {
                    mediaPlayer.start();
                    if (cb != null) cb.onAyah(ayah, true);
                }
            });
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mediaPlayer) {
                    if (ayah < last) {
                        ayah++;
                        release();
                        play();
                    } else {
                        if (cb != null) cb.onAyah(ayah, false);
                        stop();
                    }
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer mediaPlayer, int what, int extra) {
                    if (cb != null) cb.onAyah(ayah, false);
                    stop();
                    return true;
                }
            });
            mp.prepareAsync();
        } catch (Throwable t) {
            if (cb != null) cb.onAyah(ayah, false);
        }
    }

    private static void release() {
        try {
            if (mp != null) mp.release();
        } catch (Throwable ignored) {
        }
        mp = null;
    }

    public static void stop() {
        release();
        if (cb != null) cb.onAyah(ayah, false);
        cb = null;
    }

    public static boolean active() {
        return mp != null;
    }
}

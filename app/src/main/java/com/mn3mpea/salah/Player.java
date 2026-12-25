package com.mn3mpea.salah;

import android.content.Context;
import android.media.MediaPlayer;

import java.io.File;

/** مشغّل بسيط: بيشتغل من الملف لو السورة متحمّلة، وإلا بيبثّها. */
public final class Player {

    private static MediaPlayer mp;
    private static String key;

    public interface State {
        void onState(boolean playing, String label);
    }

    public static void toggle(Context c, Audio.Reciter r, int surah, final State cb) {
        String k = r.id + ":" + surah;
        try {
            if (mp != null && k.equals(key)) {
                if (mp.isPlaying()) {
                    mp.pause();
                    cb.onState(false, "كمّل");
                } else {
                    mp.start();
                    cb.onState(true, "وقّف");
                }
                return;
            }
            stop();
            File f = Audio.localFile(c, r, surah);
            mp = new MediaPlayer();
            if (f.exists()) {
                mp.setDataSource(f.getAbsolutePath());
            } else if (Audio.juzBundled(r, surah)) {
                android.content.res.AssetFileDescriptor afd = c.getAssets().openFd(Audio.juzAsset(surah));
                mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
                afd.close();
            } else {
                mp.setDataSource(Audio.url(r, surah));
            }
            key = k;
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer mediaPlayer) {
                    mediaPlayer.start();
                    cb.onState(true, "وقّف");
                }
            });
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mediaPlayer) {
                    cb.onState(false, "استمع");
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer mediaPlayer, int what, int extra) {
                    cb.onState(false, "استمع");
                    return true;
                }
            });
            mp.prepareAsync();
        } catch (Throwable t) {
            cb.onState(false, "استمع");
        }
    }

    public static void stop() {
        try {
            if (mp != null) mp.release();
        } catch (Throwable ignored) {
        }
        mp = null;
        key = null;
    }
}

package com.serverroom.rescue;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

final class Sounds {
    static final int OK = 0, ALARM = 1, WRONG = 2, LOST = 3, WIN = 4, CLICK = 5;
    private static final float[] VOLUME = {0.7f, 0.35f, 0.7f, 0.9f, 0.9f, 0.5f};
    private final SoundPool pool;
    private final int[] ids;

    Sounds(Context c) {
        pool = new SoundPool.Builder().setMaxStreams(5).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        ids = new int[] {
            pool.load(c, R.raw.ok, 1), pool.load(c, R.raw.alarm, 1), pool.load(c, R.raw.wrong, 1),
            pool.load(c, R.raw.lost, 1), pool.load(c, R.raw.win, 1),
            pool.load(c, R.raw.click, 1)
        };
    }

    void play(int i) { pool.play(ids[i], VOLUME[i], VOLUME[i], 1, 0, 1); }
    void release() { pool.release(); }
}

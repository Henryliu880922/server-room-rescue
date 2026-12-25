package com.serverroom.rescue;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;

/** The background music, res/raw/music.ogg. Replace that file to change the song. */
final class Music {
    /** Quieter than the sound effects. */
    private static final float VOLUME = 0.3f;
    private final Context context;
    private final AudioManager audio;
    private final AudioAttributes attributes = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
    private final AudioFocusRequest focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener(this::onFocus).build();
    private MediaPlayer player;
    private boolean on;

    Music(Context c) {
        context = c;
        audio = c.getSystemService(AudioManager.class);
    }

    /** True while another app plays music. Ask before the game makes a sound of its own. */
    boolean othersPlaying() { return audio.isMusicActive(); }

    /** Starts the song, or pauses it where it is. */
    void set(boolean want) {
        if (want == on) return;
        if (want) {
            if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return;
            if (player == null) {
                player = MediaPlayer.create(context, R.raw.music, attributes, AudioManager.AUDIO_SESSION_ID_GENERATE);
                if (player == null) {
                    audio.abandonAudioFocusRequest(focus);
                    return;
                }
                player.setLooping(true);
                player.setVolume(VOLUME, VOLUME);
            }
            on = true;
            player.start();
        } else {
            on = false;
            player.pause();
            audio.abandonAudioFocusRequest(focus);
        }
    }

    /** A phone call or another app takes over the sound, or gives it back. */
    private void onFocus(int change) {
        if (!on) return;
        if (change == AudioManager.AUDIOFOCUS_GAIN) player.start();
        else if (change == AudioManager.AUDIOFOCUS_LOSS) set(false);
        else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) player.pause();
    }

    void release() {
        set(false);
        if (player != null) player.release();
        player = null;
    }
}

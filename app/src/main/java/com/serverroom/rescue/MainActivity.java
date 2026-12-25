package com.serverroom.rescue;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.Activity;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.window.OnBackInvokedDispatcher;

public final class MainActivity extends Activity {
    private GameView view;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        view = new GameView(this);
        setContentView(view);
        if (Build.VERSION.SDK_INT >= 33) listenForBack();
    }

    /** Android 16 no longer calls onBackPressed. */
    @TargetApi(33)
    private void listenForBack() {
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, () -> { if (!view.onBack()) finish(); });
    }

    @Override
    protected void onResume() {
        super.onResume();
        view.onReturn();
    }

    @Override
    protected void onPause() {
        view.onLeave();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        view.release();
        super.onDestroy();
    }

    /** Back on Android 12 and older; newer versions use listenForBack. */
    @SuppressLint("GestureBackNavigation")
    @Override
    public void onBackPressed() {
        if (!view.onBack()) super.onBackPressed();
    }
}

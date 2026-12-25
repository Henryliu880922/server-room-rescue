package com.serverroom.rescue;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.graphics.Rect;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Toast;

/** Connects the rules, the drawing, the touches and the sounds. */
public final class GameView extends View {
    private final Renderer renderer = new Renderer();
    private final Tools tools = new Tools();
    private final Ui ui = new Ui();
    private final SharedPreferences prefs;
    private final Sounds sounds;
    private final Music music;
    /** The app is in front, and no other app was playing music when it got there. */
    private boolean mayPlayMusic;
    private Game game = new Game(0, 0, true, Game.DEFAULT_ROUND, 1);
    private long last, ignoreTapsUntil;
    private Insets insets = Insets.NONE;
    /** The finger that works a tool, and the fault it was put down for. */
    private int pointer = -1, target = -1, targetSerial;

    public GameView(Context context) {
        super(context);
        prefs = context.getSharedPreferences("game", Context.MODE_PRIVATE);
        ui.sound = prefs.getBoolean("sound", true);
        ui.music = prefs.getBoolean("music", true);
        ui.level = Math.max(0, Math.min(Game.LEVELS.length - 1, prefs.getInt("level", 0)));
        loadLevel();
        ui.version = versionName(context);
        ui.developer = context.getString(R.string.developer_name);
        ui.about = context.getString(R.string.about_text);
        sounds = new Sounds(context);
        music = new Music(context);
        setKeepScreenOn(true);
    }

    /** The versionName from app/build.gradle.kts. */
    private static String versionName(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    // ---- layout ----

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        this.insets = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        place();
        return insets;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        // Turned or resized in the middle of a round: everything moves, so let the player catch up.
        if (oldW > 0 && ui.screen == Ui.PLAY) show(Ui.PAUSED);
        else place();
    }

    private void place() {
        renderer.layout(getWidth(), getHeight(), insets.left, insets.top, insets.right, insets.bottom, ui.screen);
        // A finger that is still down belongs to the old positions.
        pointer = -1;
        tools.cancel();
        boolean brief = ui.screen == Ui.BRIEF;
        tools.layout(renderer.toolsLeft, brief ? renderer.briefTop : renderer.playTop, brief ? renderer.briefBottom : renderer.playBottom);
        // Swipes on the tools start close to the edge; keep Android from reading them as Back.
        if (Build.VERSION.SDK_INT >= 29) {
            boolean busy = brief || ui.screen == Ui.PLAY;
            Rect area = new Rect((int) Math.max(0, renderer.toPxX(renderer.toolsLeft)), (int) renderer.toPx(tools.zones[0].t), getWidth(), (int) renderer.toPx(tools.zones[3].b));
            setSystemGestureExclusionRects(busy ? java.util.Collections.singletonList(area)
                    : java.util.Collections.<Rect>emptyList());
        }
    }

    private void show(int screen) {
        ui.screen = screen;
        ignoreTapsUntil = 0;
        place();
        updateMusic();
    }

    private void updateMusic() { music.set(mayPlayMusic && ui.wantsMusic()); }

    // ---- every frame ----

    @Override
    protected void onDraw(Canvas canvas) {
        long now = SystemClock.uptimeMillis();
        float dt = last == 0 ? 0 : Math.min(0.1f, (now - last) / 1000f);
        last = now;
        ui.clock += dt;
        if (ui.screen == Ui.PLAY || ui.screen == Ui.BRIEF) {
            tools.update(dt);
            if (tools.takeClick()) click();
        }
        if (ui.screen == Ui.PLAY) {
            game.update(dt);
            // The device went offline under the player's finger: drop the gesture.
            if (tools.active != Tools.NONE && target >= 0 && !game.waiting(target, targetSerial)) tools.cancel();
            react(game.takeEvents());
        }
        renderer.draw(canvas, ui, game, tools);
        postInvalidateOnAnimation();
    }

    private void react(int e) {
        if ((e & Game.EV_FIXED) != 0) play(Sounds.OK);
        if ((e & Game.EV_ALARM) != 0) play(Sounds.ALARM);
        if ((e & Game.EV_WRONG) != 0) { play(Sounds.WRONG); buzz(); }
        if ((e & Game.EV_LOST) != 0) { play(Sounds.LOST); buzz(); }
        if ((e & Game.EV_END) != 0) finishRound();
    }

    private void finishRound() {
        ui.newBest = game.score > ui.best[ui.level];
        if (ui.newBest) {
            ui.best[ui.level] = game.score;
            prefs.edit().putInt(bestKey(ui.level), game.score).apply();
        }
        if (game.survived()) play(Sounds.WIN);
        show(Ui.RESULT);
        // Taps left over from the last seconds of the round.
        ignoreTapsUntil = SystemClock.uptimeMillis() + 700;
    }

    private void play(int id) { if (ui.sound) sounds.play(id); }
    private void buzz() { performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); }
    private void click() { performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); play(Sounds.CLICK); }

    // ---- settings ----

    private int roundOf(int level) {
        return prefs.getInt("round_" + level, Game.DEFAULT_ROUND);
    }

    private int patienceOf(int level) {
        return Math.max(0, Math.min(Game.PATIENCE.length - 1, prefs.getInt("patience_" + level, 0)));
    }

    /** Each level keeps a best score for every combination of times. */
    private String bestKey(int level) { return "best_" + level + "_" + roundOf(level) + "_" + patienceOf(level); }

    private void loadLevel() {
        ui.hints = prefs.getBoolean("hints_" + ui.level, Game.LEVELS[ui.level].hintsByDefault);
        ui.round = roundOf(ui.level);
        ui.patience = patienceOf(ui.level);
        for (int i = 0; i < ui.best.length; i++) ui.best[i] = prefs.getInt(bestKey(i), 0);
    }

    private void chooseLevel(int i) {
        ui.level = i;
        prefs.edit().putInt("level", i).apply();
        loadLevel();
        play(Sounds.CLICK);
    }

    private void toggleHints() {
        prefs.edit().putBoolean("hints_" + ui.level, !ui.hints).apply();
        loadLevel();
        play(Sounds.CLICK);
    }

    private void toggleMusic() {
        ui.music = !ui.music;
        prefs.edit().putBoolean("music", ui.music).apply();
        mayPlayMusic = true;
        updateMusic();
        play(Sounds.CLICK);
    }

    private void changeRound(int by) {
        int next = Math.max(Game.MIN_ROUND, Math.min(Game.MAX_ROUND, ui.round + by));
        if (next == ui.round) return;
        prefs.edit().putInt("round_" + ui.level, next).apply();
        loadLevel();
        play(Sounds.CLICK);
    }

    private void choosePatience(int i) {
        prefs.edit().putInt("patience_" + ui.level, i).apply();
        loadLevel();
        play(Sounds.CLICK);
    }

    private void openPrivacyPolicy() {
        play(Sounds.CLICK);
        try {
            getContext().startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(getContext().getString(R.string.privacy_url))));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(getContext(), R.string.no_browser, Toast.LENGTH_LONG).show();
        }
    }

    private void brief(boolean helpOnly) {
        ui.helpOnly = helpOnly;
        java.util.Arrays.fill(ui.tried, false);
        tools.setLevel(Game.LEVELS[ui.level]);
        show(Ui.BRIEF);
    }

    private void start() {
        game = new Game(System.nanoTime(), ui.level, ui.hints, ui.round, Game.PATIENCE[ui.patience]);
        tools.setLevel(game.level);
        show(Ui.PLAY);
    }

    // ---- touches ----

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int n = e.getActionIndex();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
                tap(e.getPointerId(n), renderer.toX(e.getX(n)), renderer.toY(e.getY(n)));
                break;
            case MotionEvent.ACTION_MOVE:
                int at = pointer < 0 ? -1 : e.findPointerIndex(pointer);
                if (at < 0) break;
                for (int h = 0; h < e.getHistorySize(); h++)
                    finish(tools.move(renderer.toX(e.getHistoricalX(at, h)), renderer.toY(e.getHistoricalY(at, h))));
                finish(tools.move(renderer.toX(e.getX(at)), renderer.toY(e.getY(at))));
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                if (e.getPointerId(n) != pointer) break;
                pointer = -1;
                finish(tools.up());
                break;
            case MotionEvent.ACTION_CANCEL:
                pointer = -1;
                tools.cancel();
                break;
            default:
        }
        return true;
    }

    /** Puts a finger on a tool; the gesture belongs to the device selected at this moment. */
    private void grab(int id, float x, float y) {
        if (!tools.down(x, y)) return;
        pointer = id;
        target = game.selected;
        targetSerial = target < 0 ? 0 : game.devices[target].serial;
    }

    private void finish(int kind) {
        if (kind == Tools.NONE) return;
        if (ui.screen == Ui.BRIEF) {
            ui.tried[kind] = true;
            tools.say(kind, "做對了", true);
            play(Sounds.OK);
        } else if (ui.screen == Ui.PLAY) {
            game.act(kind, target, targetSerial);
        }
    }

    private void tap(int id, float x, float y) {
        if (SystemClock.uptimeMillis() < ignoreTapsUntil) return;
        switch (ui.screen) {
            case Ui.TITLE:
                if (hit(renderer.main, x, y)) {
                    play(Sounds.CLICK);
                    show(Ui.MENU);
                    // The second tap of a double tap would land on a setting.
                    ignoreTapsUntil = SystemClock.uptimeMillis() + 300;
                }
                break;
            case Ui.MENU:
                for (int i = 0; i < Game.LEVELS.length; i++) if (hit(renderer.levels[i], x, y)) chooseLevel(i);
                for (int i = 0; i < Game.PATIENCE.length; i++) if (hit(renderer.patience[i], x, y)) choosePatience(i);
                if (hit(renderer.hints, x, y)) toggleHints();
                else if (hit(renderer.less, x, y)) changeRound(-Game.ROUND_STEP);
                else if (hit(renderer.more, x, y)) changeRound(Game.ROUND_STEP);
                else if (hit(renderer.start, x, y)) brief(false);
                else if (hit(renderer.corner, x, y)) brief(true);
                else if (hit(renderer.about, x, y)) show(Ui.ABOUT);
                else if (hit(renderer.music, x, y)) toggleMusic();
                else if (hit(renderer.sound, x, y)) {
                    ui.sound = !ui.sound;
                    prefs.edit().putBoolean("sound", ui.sound).apply();
                    play(Sounds.OK);
                }
                break;
            case Ui.ABOUT:
                if (hit(renderer.corner, x, y)) show(Ui.MENU);
                else if (hit(renderer.privacy, x, y)) openPrivacyPolicy();
                break;
            case Ui.BRIEF:
                if (hit(renderer.corner, x, y)) show(Ui.MENU);
                else if (hit(renderer.main, x, y)) {
                    if (ui.helpOnly) show(Ui.MENU);
                    else start();
                } else grab(id, x, y);
                break;
            case Ui.PLAY:
                if (hit(renderer.pause, x, y)) { show(Ui.PAUSED); return; }
                for (int i = 0; i < Game.DEVICES; i++) if (hit(renderer.rows[i], x, y)) game.select(i);
                grab(id, x, y);
                break;
            case Ui.PAUSED:
                if (hit(renderer.main, x, y)) show(Ui.PLAY);
                else if (hit(renderer.second, x, y)) show(Ui.MENU);
                break;
            default:
                if (hit(renderer.main, x, y)) start();
                else if (hit(renderer.second, x, y)) show(Ui.MENU);
        }
    }

    private static boolean hit(RectF r, float x, float y) { return r.contains(x, y); }

    // ---- called by the activity ----

    /** The app comes to the front. Music from another app keeps playing instead of ours. */
    public void onReturn() {
        mayPlayMusic = !music.othersPlaying();
        updateMusic();
    }

    /** Leaving the app stops the music and pauses a running round. */
    public void onLeave() {
        mayPlayMusic = false;
        updateMusic();
        if (ui.screen == Ui.PLAY) show(Ui.PAUSED);
        last = 0;
    }

    /** Returns true when Back was used inside the game. */
    public boolean onBack() {
        if (ui.screen == Ui.TITLE) return false;
        show(ui.screen == Ui.PLAY ? Ui.PAUSED : ui.screen == Ui.MENU ? Ui.TITLE : Ui.MENU);
        return true;
    }

    public void release() {
        sounds.release();
        music.release();
    }
}

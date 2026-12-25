package com.serverroom.rescue;

import java.util.Random;

/**
 * The four gestures. Each tool has its own zone on screen and its own movement:
 * fan (swipe back and forth), cable (drag to the lit port), power (hold, release on green),
 * disk (pull out, push back). No Android classes, so it can be tested on a plain JVM.
 * Positions are in the 1080-wide space of the Renderer.
 */
public final class Tools {
    public static final int NONE = -1;
    /** Finger travel needed to cool a device. */
    static final float FAN_TRAVEL = 1400f;
    static final float DISK_TRAVEL = 190f;
    static final float HOLD_LIMIT = 2f;

    public static final class Zone {
        public float l, t, r, b;
        public float cx() { return (l + r) / 2; }
        /** Middle of the part below the caption. */
        public float cy() { return (t + 62 + b - 14) / 2; }
        boolean has(float x, float y) { return x >= l && x < r && y >= t && y < b; }
    }

    public final Zone[] zones = new Zone[Game.KINDS];
    /** The tool under the finger, or NONE. */
    public int active = NONE;
    /** Seconds since the last touch ended. */
    public float idle;

    public float fan, fanAngle, fanSpeed;
    public int ports = 3, litPort;
    public float plugX, plugY;
    public float held, greenStart = 0.6f, greenEnd = 1.05f;
    public float pull;
    public boolean diskOut;

    /** A short remark in one zone, such as "放太早". */
    public String note = "";
    public int noteKind = NONE;
    public boolean noteGood;
    public float noteTime;

    private final Random rnd = new Random();
    private float lastX, lastY, grabX;
    private boolean click;

    public Tools() {
        for (int i = 0; i < zones.length; i++) zones[i] = new Zone();
    }

    /** Places the zones two by two between two heights, in the column that starts at left. */
    public void layout(float left, float top, float bottom) {
        float h = (bottom - top - 16) / 2;
        for (int i = 0; i < zones.length; i++) {
            Zone z = zones[i];
            z.l = left + 40 + (i % 2) * 508;
            z.r = z.l + 492;
            z.t = top + (i / 2) * (h + 16);
            z.b = z.t + h;
        }
        home();
    }

    public void setLevel(Game.Level level) {
        ports = level.ports;
        greenStart = level.greenStart;
        greenEnd = level.greenEnd;
        reset();
    }

    public void reset() {
        active = NONE;
        fan = fanSpeed = held = pull = 0;
        diskOut = false;
        noteTime = 0;
        idle = 0;
        litPort = rnd.nextInt(ports);
        home();
    }

    /** Drops the current gesture, for example when its device just went offline. */
    public void cancel() {
        if (active == Game.LINK) home();
        if (active == Game.DISK) { pull = 0; diskOut = false; }
        fan = held = 0;
        active = NONE;
        idle = 0;
    }

    public float portX(int i) {
        Zone z = zones[Game.LINK];
        return ports == 2 ? z.l + 265 + i * 150 : z.l + 205 + i * 115;
    }

    /** True once after the disk came out or the power light turned green. */
    public boolean takeClick() { boolean c = click; click = false; return c; }

    public boolean green() { return held >= greenStart && held <= greenEnd; }

    public boolean down(float x, float y) {
        if (active != NONE) return false;
        for (int i = 0; i < zones.length; i++) {
            if (!zones[i].has(x, y)) continue;
            active = i;
            lastX = x;
            lastY = y;
            noteTime = 0;
            if (i == Game.LINK) { plugX = x; plugY = y; }
            if (i == Game.HANG) held = 0;
            if (i == Game.DISK) grabX = x - pull * DISK_TRAVEL;
            return true;
        }
        return false;
    }

    /** Returns the tool whose gesture was just completed, or NONE. */
    public int move(float x, float y) {
        float dx = x - lastX, dy = y - lastY;
        lastX = x;
        lastY = y;
        if (active == Game.HEAT) {
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            fan += d / FAN_TRAVEL;
            fanSpeed = Math.min(22, fanSpeed + d * 0.03f);
            if (fan >= 1) return done(Game.HEAT);
        } else if (active == Game.LINK) {
            plugX = x;
            plugY = y;
        } else if (active == Game.DISK) {
            pull = Math.max(0, Math.min(1, (x - grabX) / DISK_TRAVEL));
            // Keep the grip honest when the finger runs past either end.
            if (pull == 0) grabX = x;
            if (pull == 1) grabX = x - DISK_TRAVEL;
            if (!diskOut && pull > 0.95f) { diskOut = true; click = true; }
            else if (diskOut && pull < 0.08f) return done(Game.DISK);
        }
        return NONE;
    }

    public int up() {
        int was = active;
        active = NONE;
        idle = 0;
        if (was == Game.LINK) {
            int near = NONE;
            float best = 75;
            for (int i = 0; i < ports; i++) {
                float d = Math.abs(plugX - portX(i));
                if (d < best && Math.abs(plugY - zones[Game.LINK].cy()) < 130) { best = d; near = i; }
            }
            home();
            if (near == litPort) return done(Game.LINK);
            if (near != NONE) say(Game.LINK, "插錯孔了", false);
        } else if (was == Game.HANG) {
            boolean ok = green();
            float h = held;
            held = 0;
            if (ok) return done(Game.HANG);
            say(Game.HANG, h > greenEnd ? "按太久了" : "放太早了", false);
        } else if (was == Game.DISK) {
            pull = diskOut ? 1 : 0;
        }
        return NONE;
    }

    public void update(float dt) {
        if (active == NONE) idle += dt;
        noteTime = Math.max(0, noteTime - dt);
        fan = Math.max(0, fan - 0.3f * dt);
        fanAngle += fanSpeed * dt;
        fanSpeed = Math.max(0, fanSpeed - 14 * dt);
        if (active == Game.HANG) {
            boolean before = held >= greenStart;
            held = Math.min(HOLD_LIMIT, held + dt);
            if (!before && held >= greenStart) click = true;
        }
    }

    private int done(int kind) {
        active = NONE;
        idle = 0;
        if (kind == Game.HEAT) fan = 0;
        if (kind == Game.LINK) {
            int old = litPort;
            litPort = (old + 1 + rnd.nextInt(ports - 1)) % ports;
        }
        if (kind == Game.DISK) { pull = 0; diskOut = false; }
        return kind;
    }

    public void say(int kind, String text, boolean good) {
        note = text;
        noteKind = kind;
        noteGood = good;
        noteTime = 0.9f;
    }

    private void home() {
        plugX = zones[Game.LINK].l + 80;
        plugY = zones[Game.LINK].cy();
    }

    // ---- demonstration finger ----

    /** Seconds one demonstration takes, including a short pause. */
    public static final float[] DEMO = {1.9f, 1.4f, 1.7f, 1.7f};

    /** Writes the finger position at second t of a demonstration; returns whether it is pressing. */
    public boolean demo(int kind, float t, float[] xy) {
        Zone z = zones[kind];
        xy[1] = z.cy();
        if (kind == Game.HEAT) {
            xy[0] = z.cx() + 185 * (float) Math.sin(Math.min(t, 1.45f) * 2 * Math.PI * 2.2);
            return t < 1.45f;
        }
        if (kind == Game.LINK) {
            float from = z.l + 80;
            xy[0] = from + (portX(litPort) - from) * ease((t - 0.15f) / 0.45f);
            return t < 0.75f;
        }
        if (kind == Game.HANG) {
            xy[0] = z.cx();
            return t < (greenStart + Math.min(greenEnd, greenStart + 0.4f)) / 2;
        }
        float out = t < 0.6f ? ease((t - 0.1f) / 0.35f) : 1 - ease((t - 0.6f) / 0.35f);
        xy[0] = z.cx() - 110 + 215 * out;
        return t < 1.05f;
    }

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }
}

package com.serverroom.rescue;

import java.util.Random;

/** Game rules only. No Android classes, so the rules can be tested on a plain JVM. */
public final class Game {
    public static final int HEAT = 0, LINK = 1, HANG = 2, DISK = 3, KINDS = 4;
    public static final int DEVICES = 6;
    public static final int MAX_LIVES = 3;
    /** Length of a round in seconds. The player can change it for every level. */
    public static final int DEFAULT_ROUND = 120, MIN_ROUND = 60, MAX_ROUND = 300, ROUND_STEP = 30;
    /** Choices for the time to fix one device, as a multiple of the times in LEVELS. */
    public static final float[] PATIENCE = {1f, 1.5f, 2f};

    /** Difficulty levels. Gaps and limits are in seconds: first value at the start, second at the end. */
    public static final class Level {
        public final String name, note;
        final float gapStart, gapEnd;
        public final float limitStart, limitEnd;
        final int ports;
        final float greenStart, greenEnd;
        public final boolean hintsByDefault;
        Level(String name, String note, float gapStart, float gapEnd,
              float limitStart, float limitEnd,
              int ports, float greenStart, float greenEnd,
              boolean hintsByDefault) {
            this.name = name; this.note = note;
            this.gapStart = gapStart; this.gapEnd = gapEnd;         // time between alarms
            this.limitStart = limitStart; this.limitEnd = limitEnd; // time to fix one device
            this.ports = ports;                                     // network ports to choose from
            this.greenStart = greenStart; this.greenEnd = greenEnd; // when to release the power button
            this.hintsByDefault = hintsByDefault;
        }
    }
    public static final Level[] LEVELS = {
        new Level("新手", "步調最慢，適合第一次玩", 3.6f, 2.7f, 18f, 15f, 2, 0.5f, 1.5f, true),
        new Level("簡單", "步調輕鬆，有時間思考", 2.9f, 2.1f, 15f, 11f, 2, 0.5f, 1.25f, true),
        new Level("普通", "越接近交班越忙", 2.6f, 1.95f, 12f, 8.5f, 3, 0.55f, 1.1f, false),
        new Level("困難", "警報不斷，手要很快", 2.2f, 1.6f, 9.5f, 6.5f, 3, 0.55f, 0.95f, false),
    };
    static final float DOWN_TIME = 4f;

    public static final int EV_ALARM = 1, EV_FIXED = 2, EV_WRONG = 4, EV_LOST = 8,
            EV_END = 16;

    static final String[][] TEXTS = {
        {"CPU 98°C", "風扇停轉", "進氣溫度過高", "冷氣又壞了", "機殼燙到能煎蛋"},
        {"網路斷線", "Ping 逾時", "網路線鬆脫", "有人踢到網路線", "連接埠燈號熄滅"},
        {"系統當機", "畫面凍結", "出現藍畫面", "服務沒有回應", "滑鼠轉圈十分鐘"},
        {"硬碟故障", "RAID 降級", "硬碟發出怪聲", "磁碟出現壞軌", "讀寫錯誤暴增"},
    };

    public static final class Device {
        public int fault = -1;
        public String text = "";
        public int serial;          // tells one fault from the next on the same device
        public float left, limit;
        public float down;          // seconds until an offline device is back
        public float okFlash, badFlash;
        public float idle;          // seconds since the last fault ended
        public boolean active() { return fault >= 0; }
    }

    public final Device[] devices = new Device[DEVICES];
    public float time;
    public int score, combo, bestCombo, fixed, missed, wrong;
    public int lives = MAX_LIVES;
    public int selected = -1;
    public boolean over;
    public int bonus;
    public int lastGain;

    public final Level level;
    /** On: alarms show the colour and icon of their fix. Off: only the text helps. */
    public final boolean hints;
    /** Seconds in this round; the difficulty curve stretches with it. */
    public final int round;
    /** One of PATIENCE. */
    public final float patience;
    private final Random rnd;
    private float nextSpawn = 0.6f;
    private int lastKind = -1;
    private int events;

    public Game(long seed, int levelIndex, boolean hints, int round, float patience) {
        level = LEVELS[levelIndex];
        this.hints = hints;
        this.round = round;
        this.patience = patience;
        rnd = new Random(seed);
        for (int i = 0; i < DEVICES; i++) {
            devices[i] = new Device();
            devices[i].idle = 10;
        }
    }

    public boolean survived() { return over && lives > 0; }
    public float remaining() { return Math.max(0, round - time); }
    public int multiplier() { return Math.min(5, 1 + combo / 5); }

    /** Returns the EV_ flags raised since the last call. */
    public int takeEvents() { int e = events; events = 0; return e; }

    static float lerp(float a, float b, float t) { return a + (b - a) * Math.max(0, Math.min(1, t)); }
    /** 0 at the start, 1 for the last tenth of the round, when the game is at its hardest. */
    private float progress() { return time / (round * 0.9f); }
    float spawnGap() { return lerp(level.gapStart, level.gapEnd, progress()); }
    float faultLimit() { return patience * lerp(level.limitStart, level.limitEnd, progress()); }

    public void update(float dt) {
        if (over) return;
        time += dt;

        for (int i = 0; i < DEVICES; i++) {
            Device d = devices[i];
            d.okFlash = Math.max(0, d.okFlash - dt);
            d.badFlash = Math.max(0, d.badFlash - dt);
            if (d.down > 0) {
                d.down -= dt;
                if (d.down <= 0) { d.down = 0; d.idle = 0; }
            } else if (d.active()) {
                d.left -= dt;
                if (d.left <= 0) lose(i);
            } else {
                d.idle += dt;
            }
            if (over) return;
        }

        if (time >= round) {
            bonus = lives * 500;
            score += bonus;
            finish();
            return;
        }
        nextSpawn -= dt;
        if (nextSpawn <= 0) {
            nextSpawn = spawn() ? spawnGap() * (0.8f + 0.4f * rnd.nextFloat()) : 0.25f;
        }
        if (selected < 0) selected = mostUrgent();
    }

    private boolean spawn() {
        int free = 0;
        for (Device d : devices) if (!d.active() && d.down <= 0 && d.idle > 0.8f) free++;
        if (free == 0) return false;
        int pick = rnd.nextInt(free);
        for (Device d : devices) {
            if (d.active() || d.down > 0 || d.idle <= 0.8f) continue;
            if (pick-- > 0) continue;
            int kind = rnd.nextInt(KINDS);
            if (kind == lastKind) kind = rnd.nextInt(KINDS);
            lastKind = kind;
            d.fault = kind;
            d.serial++;
            // The first two texts are the plain ones; use only those at the very start.
            d.text = TEXTS[kind][rnd.nextInt(time < 12 ? 2 : TEXTS[kind].length)];
            d.limit = d.left = faultLimit();
            events |= EV_ALARM;
            return true;
        }
        return false;
    }

    private int mostUrgent() {
        int best = -1;
        for (int i = 0; i < DEVICES; i++)
            if (devices[i].active() && (best < 0 || devices[i].left < devices[best].left)) best = i;
        return best;
    }

    public void select(int i) {
        if (!over && i >= 0 && i < DEVICES && devices[i].active()) selected = i;
    }

    /** True while the fault that a gesture was started for is still there. */
    public boolean waiting(int device, int serial) {
        return !over && device >= 0 && devices[device].active() && devices[device].serial == serial;
    }

    /** Applies one of the four fixes to a device; serial names the fault it was meant for. */
    public void act(int kind, int device, int serial) {
        if (!waiting(device, serial)) return;
        Device d = devices[device];
        if (kind == d.fault) {
            combo++;
            bestCombo = Math.max(bestCombo, combo);
            fixed++;
            lastGain = (100 + Math.round(100 * d.left / d.limit)) * multiplier();
            score += lastGain;
            clear(d);
            d.okFlash = 0.6f;
            if (device == selected) selected = mostUrgent();
            events |= EV_FIXED;
        } else {
            wrong++;
            combo = 0;
            d.badFlash = 0.4f;
            d.left -= d.limit * 0.3f;
            events |= EV_WRONG;
            if (d.left <= 0) lose(device);
        }
    }

    private void clear(Device d) {
        d.fault = -1;
        d.text = "";
        d.idle = 0;
    }

    private void lose(int i) {
        Device d = devices[i];
        clear(d);
        d.down = DOWN_TIME;
        combo = 0;
        missed++;
        lives--;
        events |= EV_LOST;
        if (i == selected) selected = mostUrgent();
        if (lives <= 0) finish();
    }

    private void finish() {
        over = true;
        selected = -1;
        events |= EV_END;
    }

    public String rank() {
        if (!survived()) return missed > 0 && time < 25 ? "第一天上班" : "被叫回來加班";
        if (missed == 0 && wrong == 0) return "機房之神";
        if (missed == 0) return "資深 SRE";
        if (missed == 1) return "可靠的網管";
        return "驚險下班";
    }
}

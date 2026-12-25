package com.serverroom.rescue;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

/**
 * Draws every screen. Works in a virtual space scaled to the real screen: one column 1080 units
 * wide, or two such columns side by side when the window is wide.
 */
public final class Renderer {
    static final int BG = 0xFF10151C, PANEL = 0xFF1B232E, PANEL_ON = 0xFF283443, EDGE = 0xFF33404F;
    static final int TEXT = 0xFFF1F5F9, DIM = 0xFF94A3B5, GOOD = 0xFF4ADE80, ALARM = 0xFFFF5A52;
    static final int[] KIND = {0xFFFFA23A, 0xFF45B5FF, 0xFFC08BFF, 0xFFFFDC4A};
    static final String[] ACTION = {"散熱", "接線", "重開", "換碟"};
    static final String[] SYMPTOM = {"設備過熱", "網路斷線", "系統當機", "硬碟故障"};
    static final String[] GESTURE = {"快速來回滑", "拖到亮燈的孔", "長按到綠燈放開", "拉出再推回"};
    static final String[] PATIENCE = {"標準", "長", "更長"};
    static final String[] NAMES = {"網站主機", "郵件伺服器", "資料庫", "檔案伺服器", "核心交換器", "備份主機"};
    static final String[] RULES = {
        "設備亮紅燈時，看它出了什麼狀況",
        "在工具上做對應的手勢，就能修好",
        "會先選好最急的設備，也可以自己點選別台",
        "做錯會扣那台的時間，三台沒救到就結束",
    };

    public final RectF[] rows = new RectF[Game.DEVICES];
    public final RectF[] levels = new RectF[Game.LEVELS.length];
    public final RectF pause = new RectF(), sound = new RectF(), corner = new RectF(), about = new RectF(), start = new RectF();
    public final RectF music = new RectF(), hints = new RectF(), less = new RectF(), more = new RectF();
    public final RectF[] patience = new RectF[Game.PATIENCE.length];
    public final RectF main = new RectF(), second = new RectF(), privacy = new RectF();
    /** Where the tools go while playing and on the explanation page. */
    public float playTop, playBottom, briefTop, briefBottom;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final float[] finger = new float[2];
    private final Typeface bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD);
    private float scale = 1, offX, H = 2000, top;
    /** Two columns: width of both, and where the second one starts. With one column B is 0. */
    private boolean wide;
    private float W = 1080, B;
    public float toolsLeft;
    private Canvas c;

    public Renderer() {
        for (int i = 0; i < rows.length; i++) rows[i] = new RectF();
        for (int i = 0; i < levels.length; i++) levels[i] = new RectF();
        for (int i = 0; i < patience.length; i++) patience[i] = new RectF();
    }

    /** Call when the size, the system bars or the page change. Sizes are in pixels. */
    public void layout(int w, int h, int insetLeft, int insetTop, int insetRight, int insetBottom, int screen) {
        float room = Math.max(1, w - insetLeft - insetRight), usable = Math.max(1, h - insetTop - insetBottom);
        float one = Math.min(room / 1080, usable / 1640), two = Math.min(room / 2160, usable / 1000);
        wide = two >= one * 0.9f;
        scale = wide ? two : one;
        W = wide ? 2160 : 1080;
        B = toolsLeft = wide ? 1080 : 0;
        offX = insetLeft + (room - W * scale) / 2;
        top = insetTop / scale;
        H = (h - insetBottom) / scale;

        // Play: devices above, tools below; or devices left, score and tools right.
        playBottom = H - 40;
        playTop = wide ? Math.max(top + 232, playBottom - 860)
                : playBottom - Math.max(470, Math.min(660, (H - top) * 0.3f));
        float y0 = top + (wide ? 40 : 232), y1 = wide ? playBottom : playTop - 30, gap = 14;
        float rh = Math.min(240, (y1 - y0 - gap * 5) / 6);
        y0 += Math.max(0, (y1 - y0 - rh * 6 - gap * 5) / 2);
        for (int i = 0; i < rows.length; i++) {
            float y = y0 + i * (rh + gap);
            rows[i].set(40, y, 1040, y + rh);
        }
        pause.set(B + 920, top + 30, B + 1040, top + 150);

        // Menu.
        sound.set(B + 920, top + 30, B + 1040, top + 150);
        music.set(B + 784, top + 30, B + 904, top + 150);
        float cl = screen == Ui.MENU ? B + 40 : 40;
        corner.set(cl, top + 30, cl + 190, top + 150);
        float ty = menuY() + 200, lh = Math.min(215, (H - (wide ? 30 : 640) - ty) / levels.length);
        for (int i = 0; i < levels.length; i++) levels[i].set(80, ty + i * lh, 1000, ty + (i + 1) * lh - 14);
        about.set(B + 246, top + 30, B + 436, top + 150);
        start.set(B + 80, H - 220, B + 1000, H - 45);
        hints.set(B + 80, H - 612, B + 1000, H - 500);
        less.set(B + 520, H - 488, B + 660, H - 376);
        more.set(B + 860, H - 488, B + 1000, H - 376);
        for (int i = 0; i < patience.length; i++)
            patience[i].set(B + 406 + i * 198, H - 364, B + 604 + i * 198, H - 252);
        float ml = 140 + (!wide ? 0 : screen == Ui.PAUSED ? 540 : screen == Ui.RESULT ? B : 0);
        main.set(ml, H - 350, ml + 800, H - 170);
        second.set(ml, H - 150, ml + 800, H - 40);
        float pt = wide ? (top + H) / 2 + 200 : H - 220;
        privacy.set(B + 290, pt, B + 790, pt + 120);

        // Explanation page: rules, tools to try, start button.
        briefTop = top + (wide ? 120 : 560);
        briefBottom = Math.min(H - (wide ? 40 : 390), briefTop + 860);
    }

    private float menuY() { return wide ? top + 90 + (H - top - 1000) * 0.2f : top + Math.max(235, (H - top) * 0.13f); }

    public float toX(float px) { return (px - offX) / scale; }
    public float toY(float py) { return py / scale; }
    public float toPx(float y) { return y * scale; }
    public float toPxX(float x) { return x * scale + offX; }

    public void draw(Canvas canvas, Ui ui, Game g, Tools tools) {
        c = canvas;
        c.drawColor(BG);
        c.save();
        c.translate(offX, 0);
        c.scale(scale, scale);
        if (ui.screen == Ui.TITLE) title(ui.clock);
        else if (ui.screen == Ui.MENU) menu(ui);
        else if (ui.screen == Ui.BRIEF) brief(ui, tools);
        else if (ui.screen == Ui.ABOUT) about(ui);
        else if (ui.screen == Ui.RESULT) result(g, ui.best[ui.level], ui.newBest);
        else {
            play(g, tools, ui.clock);
            if (ui.screen == Ui.PAUSED) paused();
        }
        c.restore();
    }

    // ---- screens ----

    private void title(float clock) {
        if (wide) {
            float ground = H - 90, up = ground - Math.min(1240, (ground - top) * 0.88f);
            rack(B - 110, up + 70, B + 250, ground, 1, clock, false);
            rack(B + 830, up + 70, B + 1190, ground, 2, clock, false);
            rack(B + 290, up, B + 790, ground, 0, clock, true);
            box(-3000, ground, 5160, ground + 6, EDGE, 0);
            text("機房救火", 540, (top + main.top) / 2 + 90, 200, TEXT, Paint.Align.CENTER, true);
            button(main, "開始遊戲", GOOD);
            return;
        }
        float floor = main.top - 110, room = floor - top;
        float roof = floor - Math.min(1240, room * 0.64f);
        rack(-190, roof + 70, 230, floor, 1, clock, false);
        rack(850, roof + 70, 1270, floor, 2, clock, false);
        rack(270, roof, 810, floor, 0, clock, true);
        box(-2000, floor, 3080, floor + 6, EDGE, 0);
        text("機房救火", 540, top + (roof - top) * 0.5f + 70, 200, TEXT, Paint.Align.CENTER, true);
        button(main, "開始遊戲", GOOD);
    }

    /** A cabinet full of servers. In the lively one a server keeps failing and getting repaired. */
    private void rack(float l, float t, float rr, float b, int seed, float clock, boolean lively) {
        box(l, t, rr, b, lively ? PANEL : 0xFF151C25, 24);
        int n = Math.max(1, Math.round((b - t - 40) / 104));
        float h = (b - t - 40) / n, cycle = 2.6f;
        int turn = (int) (clock / cycle), sick = (turn * 10007 + 2) % n;
        float at = clock % cycle;
        for (int i = 0; i < n; i++) {
            float y = t + 20 + i * h, cy = y + h / 2;
            boolean bad = lively && i == sick && at < 1.8f, cured = lively && i == sick && !bad;
            box(l + 24, y + 7, rr - 24, y + h - 7, bad ? ALARM : cured ? 0xFF1C4A33 : lively ? PANEL_ON : PANEL, 14);
            float pulse = (clock * 1.3f + i * 0.37f + seed * 0.21f) % 1f;
            int light = bad ? TEXT : pulse < 0.7f ? GOOD : 0xFF24613C;
            if (!lively) light = pulse < 0.7f ? 0xFF2C7A4B : 0xFF1C4A33;
            circle(l + 66, cy, 12, light);
            circle(l + 102, cy, 12, bad ? TEXT : lively ? EDGE : PANEL_ON);
            for (int v = 0; v < 5; v++)
                box(rr - 176 + v * 26, cy - 18, rr - 166 + v * 26, cy + 18, bad ? 0xFFB93C36 : lively ? EDGE : PANEL_ON, 5);
        }
    }

    private void menu(Ui ui) {
        speaker(sound, ui.sound);
        note(music, ui.music);
        box(corner.left, corner.top, corner.right, corner.bottom, PANEL, 28);
        text("說明", corner.centerX(), corner.centerY() + 17, 48, TEXT, Paint.Align.CENTER, true);
        box(about.left, about.top, about.right, about.bottom, PANEL, 28);
        text("關於", about.centerX(), about.centerY() + 17, 48, TEXT, Paint.Align.CENTER, true);
        float y = menuY();
        text("機房救火", 540, y + 60, 150, TEXT, Paint.Align.CENTER, true);
        text("撐到同事來接班", 540, y + 145, 46, DIM, Paint.Align.CENTER, false);

        for (int i = 0; i < levels.length; i++) {
            RectF b = levels[i];
            boolean on = i == ui.level;
            box(b.left, b.top, b.right, b.bottom, on ? PANEL_ON : PANEL, 24);
            if (on) outline(b, GOOD, 6);
            text(Game.LEVELS[i].name, 120, b.centerY() - 2, 56, on ? TEXT : DIM, Paint.Align.LEFT, true);
            text(Game.LEVELS[i].note, 120, b.centerY() + 46, 36, DIM, Paint.Align.LEFT, false);
            if (ui.best[i] > 0) {
                text("最高分", 960, b.centerY() - 10, 34, DIM, Paint.Align.RIGHT, false);
                text("" + ui.best[i], 960, b.centerY() + 44, 48, on ? TEXT : DIM, Paint.Align.RIGHT, true);
            }
        }

        box(hints.left, hints.top, hints.right, hints.bottom, PANEL, 32);
        text("提示", B + 120, hints.centerY() + 18, 50, TEXT, Paint.Align.LEFT, true);
        text(ui.hints ? "標出該用的工具" : "只看文字判斷", B + 330, hints.centerY() + 15, 42, DIM, Paint.Align.LEFT, false);
        text(ui.hints ? "開" : "關", B + 800, hints.centerY() + 17, 48, ui.hints ? GOOD : DIM, Paint.Align.RIGHT, true);
        box(B + 830, hints.centerY() - 32, B + 954, hints.centerY() + 32, ui.hints ? GOOD : EDGE, 32);
        circle(B + (ui.hints ? 922 : 862), hints.centerY(), 24, ui.hints ? BG : DIM);

        float ty = less.centerY();
        box(B + 80, less.top, B + 1000, less.bottom, PANEL, 32);
        text("總時間", B + 120, ty + 18, 50, TEXT, Paint.Align.LEFT, true);
        step(less, false, ui.round > Game.MIN_ROUND);
        step(more, true, ui.round < Game.MAX_ROUND);
        text(ui.round + " 秒", B + 760, ty + 18, 52, TEXT, Paint.Align.CENTER, true);

        RectF first = patience[0];
        box(B + 80, first.top, B + 1000, first.bottom, PANEL, 32);
        text("修理時間", B + 120, first.centerY() + 18, 50, TEXT, Paint.Align.LEFT, true);
        for (int i = 0; i < patience.length; i++) {
            RectF b = patience[i];
            boolean on = i == ui.patience;
            if (on) box(b.left + 8, b.top + 10, b.right - 8, b.bottom - 10, TEXT, 26);
            text(PATIENCE[i], b.centerX(), b.centerY() + 17, 48, on ? BG : DIM, Paint.Align.CENTER, on);
        }
        button(start, "開始值班", GOOD);
    }

    private void step(RectF b, boolean plus, boolean can) {
        box(b.left + 8, b.top + 10, b.right - 8, b.bottom - 10, can ? PANEL_ON : PANEL, 26);
        stroke(can ? TEXT : EDGE, 9);
        line(b.centerX() - 22, b.centerY(), b.centerX() + 22, b.centerY());
        if (plus) line(b.centerX(), b.centerY() - 22, b.centerX(), b.centerY() + 22);
    }

    private void brief(Ui ui, Tools tools) {
        box(corner.left, corner.top, corner.right, corner.bottom, PANEL, 28);
        text("返回", corner.centerX(), corner.centerY() + 17, 48, TEXT, Paint.Align.CENTER, true);
        text(ui.helpOnly ? "玩法說明" : Game.LEVELS[ui.level].name + "・" + ui.round + " 秒",
                540, top + 118, 74, TEXT, Paint.Align.CENTER, true);
        for (int i = 0; i < RULES.length; i++) {
            float y = top + 238 + i * 66;
            circle(94, y - 14, 25, PANEL_ON);
            text("" + (i + 1), 94, y, 38, TEXT, Paint.Align.CENTER, true);
            text(RULES[i], 140, y + 1, 43, TEXT, Paint.Align.LEFT, false);
        }
        text("先在這裡試試四種手勢，不計時", B + 540, wide ? top + 86 : top + 528, 42, DIM, Paint.Align.CENTER, false);

        // One demonstration after another, until the player touches the tools.
        int show = Tools.NONE;
        float t = 0;
        if (tools.active == Tools.NONE && tools.idle > 0.8f) {
            float all = 0;
            for (float d : Tools.DEMO) all += d;
            t = (tools.idle - 0.8f) % all;
            show = 0;
            while (t >= Tools.DEMO[show]) t -= Tools.DEMO[show++];
        }
        for (int i = 0; i < Game.KINDS; i++) {
            tool(tools, i, SYMPTOM[i], show == i || tools.active == i);
            if (ui.tried[i]) check(tools.zones[i].r - 46, tools.zones[i].b - 42);
        }
        if (show >= 0) finger(tools, show, t);
        button(main, ui.helpOnly ? "知道了" : "開始", GOOD);
        if (!ui.helpOnly)
            text("每台開場有 " + seconds(Game.LEVELS[ui.level].limitStart * Game.PATIENCE[ui.patience])
                    + " 秒可修，之後會變短・提示" + (ui.hints ? "開" : "關"), 540, H - 90, 40, DIM, Paint.Align.CENTER, false);
    }

    private static String seconds(float s) {
        return s == Math.round(s) ? "" + Math.round(s) : "" + Math.round(s * 10) / 10f;
    }

    private void about(Ui ui) {
        box(corner.left, corner.top, corner.right, corner.bottom, PANEL, 28);
        text("返回", corner.centerX(), corner.centerY() + 17, 48, TEXT, Paint.Align.CENTER, true);
        float y = wide ? (top + H) / 2 - 228 : top + (H - top) * 0.22f;
        for (int i = 0; i < 3; i++) {
            float t = y + i * 82;
            box(400, t, 680, t + 68, i == 1 ? ALARM : EDGE, 16);
            circle(438, t + 34, 12, i == 1 ? TEXT : GOOD);
        }
        text("機房救火", 540, y + 380, 110, TEXT, Paint.Align.CENTER, true);
        text("版本 " + ui.version, 540, y + 455, 46, DIM, Paint.Align.CENTER, false);
        String[] lines = ui.about.split("\n");
        float ay = wide ? (top + H) / 2 - 190 : y + 590, ax = B + 540;
        for (int i = 0; i < lines.length; i++)
            text(lines[i], ax, ay + i * 68, 46, TEXT, Paint.Align.CENTER, false);
        text("開發者", ax, ay + 90 + lines.length * 68, 40, DIM, Paint.Align.CENTER, false);
        text(ui.developer, ax, ay + 160 + lines.length * 68, 60, TEXT, Paint.Align.CENTER, true);
        box(privacy.left, privacy.top, privacy.right, privacy.bottom, PANEL, 28);
        text("隱私權政策", privacy.centerX(), privacy.centerY() + 17, 48, TEXT, Paint.Align.CENTER, true);
    }

    private void play(Game g, Tools tools, float clock) {
        int sec = (int) Math.ceil(g.remaining());
        boolean rush = sec <= 10;
        text("" + sec, B + 540, top + 145, sec > 99 ? 125 : 145, rush ? ALARM : TEXT, Paint.Align.CENTER, true);
        text("" + g.score, B + 40, top + 95, 68, TEXT, Paint.Align.LEFT, true);
        if (g.multiplier() > 1)
            text("連續 " + g.combo + "　×" + g.multiplier(), B + 40, top + 155, 42, GOOD, Paint.Align.LEFT, true);
        else text("分數", B + 40, top + 155, 42, DIM, Paint.Align.LEFT, false);
        text("容錯", B + 700, top + 72, 38, DIM, Paint.Align.LEFT, false);
        for (int i = 0; i < Game.MAX_LIVES; i++)
            box(B + 700 + i * 58, top + 92, B + 746 + i * 58, top + 138, i < g.lives ? GOOD : EDGE, 10);
        box(pause.left, pause.top, pause.right, pause.bottom, PANEL, 28);
        box(B + 957, top + 66, B + 973, top + 114, TEXT, 4);
        box(B + 987, top + 66, B + 1003, top + 114, TEXT, 4);
        box(B + 40, top + 184, B + 1040, top + 196, EDGE, 6);
        box(B + 40, top + 184, B + 40 + 1000 * g.remaining() / g.round, top + 196, rush ? ALARM : DIM, 6);

        for (int i = 0; i < Game.DEVICES; i++) device(g, i, clock);

        int want = g.hints && g.selected >= 0 ? g.devices[g.selected].fault : Tools.NONE;
        for (int i = 0; i < Game.KINDS; i++) tool(tools, i, ACTION[i], want == i || tools.active == i);
        // With hints on, a player who hesitates gets to see the movement.
        if (want >= 0 && tools.active == Tools.NONE) {
            Game.Device d = g.devices[g.selected];
            float wait = Math.min(tools.idle, d.limit - d.left) - 2f;
            if (wait > 0) finger(tools, want, wait % Tools.DEMO[want]);
        }
    }

    private void device(Game g, int i, float clock) {
        Game.Device d = g.devices[i];
        RectF b = rows[i];
        boolean sel = g.selected == i;
        float cy = b.centerY(), k = Math.min(1, (b.bottom - b.top) / 185);
        float shake = d.badFlash > 0 ? (float) Math.sin(d.badFlash * 60) * 14 : 0;
        c.save();
        c.translate(shake, 0);
        int fill = d.okFlash > 0 ? 0xFF1C4A33 : sel ? PANEL_ON : PANEL;
        box(b.left, b.top, b.right, b.bottom, fill, 24);
        int color = g.hints && d.active() ? KIND[d.fault] : ALARM;
        if (sel) outline(b, TEXT, 7);

        if (d.down > 0) {
            circle(105, cy, 20, EDGE);
            text(NAMES[i], 170, cy - 14 * k, 40 * k, DIM, Paint.Align.LEFT, false);
            text("離線搶修中", 170, cy + 48 * k, 56 * k, ALARM, Paint.Align.LEFT, true);
        } else if (d.active()) {
            float f = Math.max(0, d.left / d.limit);
            boolean blink = f > 0.35f || ((int) (clock * 8)) % 2 == 0;
            if (g.hints) icon(d.fault, 105, cy - 6, 38 * k, color);
            else {
                circle(105, cy - 6, 30 * k, blink ? ALARM : EDGE);
                text("!", 105, cy - 6 + 18 * k, 52 * k, BG, Paint.Align.CENTER, true);
            }
            text(NAMES[i], 170, cy - 36 * k, 36 * k, DIM, Paint.Align.LEFT, false);
            text(d.text, 170, cy + 32 * k, 64 * k, TEXT, Paint.Align.LEFT, true);
            float bar = cy + 58 * k;
            box(170, bar, 1000, bar + 14, EDGE, 7);
            if (f > 0) box(170, bar, 170 + 830 * f, bar + 14, blink ? color : TEXT, 7);
        } else {
            float pulse = (clock * 1.3f + i * 0.37f) % 1f;
            circle(105, cy, 14, pulse < 0.7f ? GOOD : 0xFF24613C);
            text(NAMES[i], 170, cy + 16, 46 * k, DIM, Paint.Align.LEFT, false);
            if (d.okFlash > 0) text("修好了", 1000, cy + 18, 50 * k, GOOD, Paint.Align.RIGHT, true);
            else for (int n = 0; n < 5; n++) box(850 + n * 32, cy - 26 * k, 862 + n * 32, cy + 26 * k, EDGE, 5);
        }
        c.restore();
    }

    // ---- tools ----

    private void tool(Tools t, int kind, String name, boolean lit) {
        Tools.Zone z = t.zones[kind];
        int color = KIND[kind];
        box(z.l, z.t, z.r, z.b, lit ? PANEL_ON : PANEL, 28);
        if (lit) {
            r.set(z.l, z.t, z.r, z.b);
            stroke(color, 7);
            c.drawRoundRect(r, 28, 28, p);
        }
        text(name, z.l + 22, z.t + 50, 40, color, Paint.Align.LEFT, true);
        boolean remark = t.noteTime > 0 && t.noteKind == kind;
        text(remark ? t.note : GESTURE[kind], z.r - 22, z.t + 48, 34,
                remark ? (t.noteGood ? GOOD : ALARM) : DIM, Paint.Align.RIGHT, remark);

        float x = z.cx(), y = z.cy(), s = Math.min(78, (z.b - z.t - 90) / 2);
        if (kind == Game.HEAT) {
            fan(x, y, s, t.fanAngle, color);
            box(z.l + 30, z.b - 22, z.r - 30, z.b - 12, EDGE, 5);
            if (t.fan > 0.01f) box(z.l + 30, z.b - 22, z.l + 30 + (z.r - z.l - 60) * Math.min(1, t.fan), z.b - 12, color, 5);
        } else if (kind == Game.LINK) {
            for (int i = 0; i < t.ports; i++) {
                float px = t.portX(i);
                boolean on = i == t.litPort;
                box(px - 42, y - 42, px + 42, y + 42, on ? color : EDGE, 14);
                box(px - 24, y - 22, px + 24, y + 26, BG, 6);
                circle(px, y - 60, 9, on ? GOOD : EDGE);
            }
            stroke(color, 13);
            line(z.l + 10, y + 30, t.plugX - 30, t.plugY);
            box(t.plugX - 34, t.plugY - 26, t.plugX + 18, t.plugY + 26, TEXT, 8);
            box(t.plugX + 18, t.plugY - 14, t.plugX + 38, t.plugY + 14, color, 4);
        } else if (kind == Game.HANG) {
            boolean holding = t.active == Game.HANG;
            int state = !holding ? color : t.green() ? GOOD : t.held > t.greenEnd ? ALARM : color;
            circle(x, y, s * 0.78f, holding ? state : EDGE);
            icon(Game.HANG, x, y, s * 0.42f, holding ? BG : color);
            r.set(x - s, y - s, x + s, y + s);
            stroke(EDGE, 10);
            c.drawArc(r, 0, 360, false, p);
            if (holding) {
                stroke(state, 12);
                c.drawArc(r, -90, 360 * Math.min(1, t.held / t.greenStart), false, p);
            }
        } else {
            float bay = x - 110, dx = t.pull * 215;
            box(bay - 82, y - s, bay + 82, y + s, BG, 14);
            int face = t.diskOut ? GOOD : color;
            box(bay - 70 + dx, y - s + 10, bay + 70 + dx, y + s - 10, face, 12);
            text(t.diskOut ? "新碟" : "壞碟", bay + dx, y + 14, 42, BG, Paint.Align.CENTER, true);
            stroke(DIM, 8);
            float ax = t.diskOut ? bay + 25 : bay + 215, way = t.diskOut ? -1 : 1;
            if (t.diskOut ? t.pull > 0.8f : t.pull < 0.2f) {
                line(ax - 28 * way, y, ax + 28 * way, y);
                line(ax + 28 * way, y, ax + 8 * way, y - 18);
                line(ax + 28 * way, y, ax + 8 * way, y + 18);
            }
        }
    }

    /** The demonstration finger. */
    private void finger(Tools t, int kind, float at) {
        boolean press = t.demo(kind, at, finger);
        circle(finger[0], finger[1], press ? 40 : 52, press ? 0xB0FFFFFF : 0x40FFFFFF);
    }

    private void fan(float x, float y, float s, float angle, int color) {
        for (int i = 0; i < 3; i++) {
            double a = angle + i * Math.PI * 2 / 3;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            circle(x + ca * s * 0.52f, y + sa * s * 0.52f, s * 0.36f, color);
        }
        circle(x, y, s * 0.24f, color);
        circle(x, y, s * 0.10f, BG);
        stroke(color, s * 0.09f);
        c.drawCircle(x, y, s, p);
    }

    private void check(float x, float y) {
        circle(x, y, 28, GOOD);
        stroke(BG, 8);
        line(x - 13, y, x - 3, y + 11);
        line(x - 3, y + 11, x + 14, y - 10);
    }

    private void paused() {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF10151C);
        c.drawRect(-3000, 0, 5160, H + 1000, p);
        text("暫停中", W / 2, top + (H - top) * 0.35f, 130, TEXT, Paint.Align.CENTER, true);
        text("機房不會等人，但這裡會", W / 2, top + (H - top) * 0.35f + 90, 46, DIM, Paint.Align.CENTER, false);
        button(main, "繼續值班", GOOD);
        text("回到選單", second.centerX(), second.centerY() + 18, 50, TEXT, Paint.Align.CENTER, false);
    }

    private void result(Game g, int best, boolean newBest) {
        float y = wide ? (top + H) / 2 - 290 : top + (H - top) * 0.10f;
        text(g.level.name + (g.survived() ? "・交班成功" : "・機房全倒"), 540, y + 50, 76, g.survived() ? GOOD : ALARM, Paint.Align.CENTER, true);
        text("" + g.score, 540, y + 270, 200, TEXT, Paint.Align.CENTER, true);
        text(newBest ? "新的最高分！" : g.level.name + "最高分 " + best, 540, y + 350, 50, newBest ? GOOD : DIM, Paint.Align.CENTER, newBest);
        text("今日評價：" + g.rank(), 540, y + 480, 68, TEXT, Paint.Align.CENTER, true);
        String[] k = {"修好", "最長連續", "做錯", "沒救到", "容錯獎勵"};
        String[] v = {g.fixed + " 台", g.bestCombo + " 次", g.wrong + " 次", g.missed + " 台", "+" + g.bonus};
        float ty = wide ? top + 60 : y + 550, rh = Math.min(110, (H - 400 - ty) / 5);
        if (wide) ty += (H - 400 - ty - rh * 5) / 2;
        for (int i = 0; i < 5; i++) {
            float yy = ty + i * rh + rh / 2;
            text(k[i], B + 200, yy + 18, 50, DIM, Paint.Align.LEFT, false);
            text(v[i], B + 880, yy + 18, 50, TEXT, Paint.Align.RIGHT, true);
            if (i < 4) box(B + 200, yy + rh / 2 - 1, B + 880, yy + rh / 2 + 1, EDGE, 0);
        }
        button(main, "再值一班", GOOD);
        text("回到選單", second.centerX(), second.centerY() + 18, 50, TEXT, Paint.Align.CENTER, false);
    }

    // ---- small pieces ----

    private void button(RectF b, String label, int color) {
        box(b.left, b.top, b.right, b.bottom, color, 44);
        text(label, b.centerX(), b.centerY() + 28, 78, BG, Paint.Align.CENTER, true);
    }

    private void text(String s, float x, float y, float size, int color, Paint.Align align, boolean strong) {
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(strong ? bold : Typeface.DEFAULT);
        p.setTextSize(size);
        p.setTextAlign(align);
        p.setColor(color);
        c.drawText(s, x, y, p);
    }

    private void box(float l, float t, float rr, float b, int color, float radius) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        r.set(l, t, rr, b);
        c.drawRoundRect(r, radius, radius, p);
    }

    private void outline(RectF b, int color, float width) {
        stroke(color, width);
        c.drawRoundRect(b, 24, 24, p);
    }

    private void circle(float x, float y, float rad, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawCircle(x, y, rad, p);
    }

    private void stroke(int color, float width) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(color);
    }

    private void line(float x1, float y1, float x2, float y2) { c.drawLine(x1, y1, x2, y2, p); }

    /** Icon of a fix, centred on x, y; s is half its size. */
    private void icon(int kind, float x, float y, float s, int color) {
        if (kind == Game.HEAT) {
            fan(x, y, s, 0.5f, color);
            return;
        }
        stroke(color, s * 0.17f);
        if (kind == Game.LINK) {                       // network plug
            r.set(x - s * 0.62f, y - s * 0.75f, x + s * 0.62f, y + s * 0.35f);
            c.drawRoundRect(r, s * 0.14f, s * 0.14f, p);
            for (int i = -1; i <= 1; i++) line(x + i * s * 0.3f, y - s * 0.45f, x + i * s * 0.3f, y - s * 0.15f);
            line(x, y + s * 0.35f, x, y + s);
        } else if (kind == Game.HANG) {                // power symbol
            r.set(x - s * 0.8f, y - s * 0.7f, x + s * 0.8f, y + s * 0.9f);
            c.drawArc(r, -50, 280, false, p);
            line(x, y - s * 0.95f, x, y - s * 0.05f);
        } else {                                       // hard disk
            r.set(x - s * 0.72f, y - s * 0.95f, x + s * 0.72f, y + s * 0.95f);
            c.drawRoundRect(r, s * 0.16f, s * 0.16f, p);
            c.drawCircle(x, y - s * 0.22f, s * 0.42f, p);
            line(x + s * 0.05f, y - s * 0.15f, x - s * 0.36f, y + s * 0.6f);
        }
    }

    private void note(RectF b, boolean on) {
        box(b.left, b.top, b.right, b.bottom, PANEL, 28);
        float x = b.centerX(), y = b.centerY();
        int color = on ? TEXT : DIM;
        circle(x - 20, y + 20, 11, color);
        circle(x + 18, y + 14, 11, color);
        stroke(color, 8);
        line(x - 13, y + 20, x - 13, y - 22);
        line(x + 25, y + 14, x + 25, y - 28);
        line(x - 13, y - 22, x + 25, y - 28);
        if (!on) {
            stroke(PANEL, 22);
            line(x - 34, y - 34, x + 34, y + 34);
            stroke(DIM, 8);
            line(x - 34, y - 34, x + 34, y + 34);
        }
    }

    private void speaker(RectF b, boolean on) {
        box(b.left, b.top, b.right, b.bottom, PANEL, 28);
        float x = b.centerX() - 12, y = b.centerY();
        int color = on ? TEXT : DIM;
        stroke(color, 8);
        line(x - 24, y - 10, x - 24, y + 10);
        line(x - 24, y - 10, x - 10, y - 10);
        line(x - 24, y + 10, x - 10, y + 10);
        line(x - 10, y - 10, x + 8, y - 26);
        line(x - 10, y + 10, x + 8, y + 26);
        line(x + 8, y - 26, x + 8, y + 26);
        if (on) {
            r.set(x - 6, y - 20, x + 34, y + 20);
            c.drawArc(r, -50, 100, false, p);
        } else {
            line(x + 24, y - 12, x + 46, y + 12);
            line(x + 46, y - 12, x + 24, y + 12);
        }
    }
}

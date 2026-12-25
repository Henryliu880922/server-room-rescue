package com.serverroom.rescue;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** 遊戲規則。測試名稱會直接顯示在執行結果裡。 */
public class GameTest {
    private static final float FRAME = 1 / 60f;

    private static Game game(int level) { return new Game(1, level, true, Game.DEFAULT_ROUND, 1); }

    private static void run(Game g, float seconds) {
        for (float t = 0; t < seconds && !g.over; t += FRAME) g.update(FRAME);
    }

    /** 跑到有設備故障為止，回傳那台的編號。 */
    private static int untilFault(Game g) {
        while (g.selected < 0 && !g.over) g.update(FRAME);
        assertTrue("應該要有設備故障", g.selected >= 0);
        return g.selected;
    }

    private static void fix(Game g, int i) { g.act(g.devices[i].fault, i, g.devices[i].serial); }

    /** 每次故障都馬上修好，玩完一整局。 */
    private static Game perfectRound(int level, int round) {
        Game g = new Game(7, level, false, round, 1);
        while (!g.over) {
            g.update(FRAME);
            if (g.selected >= 0) fix(g, g.selected);
        }
        return g;
    }

    @Test public void 用對工具會修好並加分() {
        Game g = game(0);
        int i = untilFault(g);
        fix(g, i);
        assertFalse(g.devices[i].active());
        assertEquals(1, g.fixed);
        assertEquals(1, g.combo);
        assertTrue("剩越多時間分數越高，最多 200", g.score > 100 && g.score <= 200);
        assertTrue((g.takeEvents() & Game.EV_FIXED) != 0);
    }

    @Test public void 用錯工具會扣三成時間並中斷連續() {
        Game g = game(0);
        fix(g, untilFault(g));
        int i = untilFault(g);
        Game.Device d = g.devices[i];
        float before = d.left;
        g.act((d.fault + 1) % Game.KINDS, i, d.serial);
        assertTrue(d.active());
        assertEquals(before - d.limit * 0.3f, d.left, 0.001f);
        assertEquals(1, g.wrong);
        assertEquals(0, g.combo);
    }

    @Test public void 修理時間到了會離線並少一次容錯() {
        Game g = game(3);
        int i = untilFault(g);
        while (g.devices[i].active()) g.update(FRAME);
        assertEquals(Game.MAX_LIVES - 1, g.lives);
        assertEquals(1, g.missed);
        assertTrue(g.devices[i].down > 0);
    }

    @Test public void 離線的設備過一陣子會恢復() {
        Game g = game(3);
        int i = untilFault(g);
        while (g.devices[i].active()) g.update(FRAME);
        run(g, Game.DOWN_TIME + 0.1f);
        assertEquals(0, g.devices[i].down, 0);
    }

    @Test public void 三台沒救到就結束() {
        Game g = game(3);
        run(g, Game.DEFAULT_ROUND);
        assertTrue(g.over);
        assertFalse(g.survived());
        assertEquals(0, g.lives);
        assertEquals(Game.MAX_LIVES, g.missed);
        assertEquals(0, g.bonus);
    }

    @Test public void 四個難度全部修好都能交班成功() {
        for (int level = 0; level < Game.LEVELS.length; level++) {
            Game g = perfectRound(level, Game.DEFAULT_ROUND);
            assertTrue(g.level.name, g.survived());
            assertEquals(g.level.name, Game.MAX_LIVES * 500, g.bonus);
            assertEquals(g.level.name, "機房之神", g.rank());
        }
    }

    @Test public void 總時間設多長就玩多久() {
        for (int round : new int[]{Game.MIN_ROUND, Game.MAX_ROUND}) {
            Game g = perfectRound(2, round);
            assertEquals(round, g.time, 0.1f);
        }
    }

    @Test public void 修理時間設定會放大每台的時間() {
        for (int level = 0; level < Game.LEVELS.length; level++) {
            for (float patience : Game.PATIENCE) {
                Game g = new Game(1, level, true, Game.DEFAULT_ROUND, patience);
                assertEquals(Game.LEVELS[level].limitStart * patience, g.faultLimit(), 0.001f);
            }
        }
    }

    @Test public void 難度越高修理時間越短警報越密() {
        for (int i = 1; i < Game.LEVELS.length; i++) {
            Game.Level easy = Game.LEVELS[i - 1], hard = Game.LEVELS[i];
            assertTrue(hard.name, hard.limitStart < easy.limitStart && hard.limitEnd < easy.limitEnd);
            assertTrue(hard.name, hard.gapStart < easy.gapStart && hard.gapEnd < easy.gapEnd);
        }
    }

    @Test public void 連續修好會提高倍數最多五倍() {
        Game g = game(0);
        assertEquals(1, g.multiplier());
        g.combo = 5;
        assertEquals(2, g.multiplier());
        g.combo = 100;
        assertEquals(5, g.multiplier());
    }

    @Test public void 手勢只對當時那次故障有效() {
        Game g = game(0);
        int i = untilFault(g), old = g.devices[i].serial, kind = g.devices[i].fault;
        fix(g, i);
        g.act(kind, i, old);
        assertEquals(1, g.fixed);
        assertEquals(0, g.wrong);
    }

    @Test public void 自動選取最急的設備() {
        Game g = game(3);
        fix(g, untilFault(g));
        run(g, 6);
        int i = untilFault(g);
        fix(g, i);
        for (Game.Device d : g.devices)
            if (d.active()) assertTrue(g.devices[g.selected].left <= d.left);
    }
}

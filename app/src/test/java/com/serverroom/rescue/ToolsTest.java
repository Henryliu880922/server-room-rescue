package com.serverroom.rescue;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** 四種手勢的判定。 */
public class ToolsTest {
    private static Tools tools(int level) {
        Tools t = new Tools();
        t.layout(0, 1000, 1600);
        t.setLevel(Game.LEVELS[level]);
        return t;
    }

    /** 長按重開鍵幾秒後放開。 */
    private static int hold(Tools t, float seconds) {
        Tools.Zone z = t.zones[Game.HANG];
        t.down(z.cx(), z.cy());
        t.update(seconds);
        return t.up();
    }

    private static int plugInto(Tools t, int port) {
        Tools.Zone z = t.zones[Game.LINK];
        t.down(z.l + 80, z.cy());
        t.move(t.portX(port), z.cy());
        return t.up();
    }

    @Test public void 散熱要來回滑夠距離() {
        Tools t = tools(0);
        Tools.Zone z = t.zones[Game.HEAT];
        t.down(z.cx(), z.cy());
        assertEquals(Tools.NONE, t.move(z.cx() + 200, z.cy()));
        int done = Tools.NONE;
        for (int i = 0; i < 10 && done == Tools.NONE; i++) done = t.move(z.cx() + (i % 2 == 0 ? -200 : 200), z.cy());
        assertEquals(Game.HEAT, done);
    }

    @Test public void 接線要插到亮燈的孔() {
        for (int level = 0; level < Game.LEVELS.length; level++) {
            Tools t = tools(level);
            assertEquals(Tools.NONE, plugInto(t, (t.litPort + 1) % t.ports));
            assertEquals("插錯孔了", t.note);
            assertEquals(Game.LINK, plugInto(t, t.litPort));
        }
    }

    @Test public void 接好線後亮燈的孔會換位置() {
        Tools t = tools(3);
        for (int i = 0; i < 20; i++) {
            int before = t.litPort;
            plugInto(t, before);
            assertTrue(t.litPort != before && t.litPort >= 0 && t.litPort < t.ports);
        }
    }

    @Test public void 重開要在綠燈時放開() {
        for (Game.Level level : Game.LEVELS) {
            Tools t = tools(java.util.Arrays.asList(Game.LEVELS).indexOf(level));
            assertEquals(level.name, Tools.NONE, hold(t, level.greenStart - 0.1f));
            assertEquals("放太早了", t.note);
            assertEquals(level.name, Tools.NONE, hold(t, level.greenEnd + 0.1f));
            assertEquals("按太久了", t.note);
            assertEquals(level.name, Game.HANG, hold(t, (level.greenStart + level.greenEnd) / 2));
        }
    }

    @Test public void 換碟要拉出來再推回去() {
        Tools t = tools(0);
        Tools.Zone z = t.zones[Game.DISK];
        float x = z.cx() - 100;
        t.down(x, z.cy());
        assertEquals(Tools.NONE, t.move(x + Tools.DISK_TRAVEL, z.cy()));
        assertTrue(t.diskOut);
        assertEquals(Game.DISK, t.move(x, z.cy()));
    }

    @Test public void 硬碟沒拉到底不算換碟() {
        Tools t = tools(0);
        Tools.Zone z = t.zones[Game.DISK];
        float x = z.cx() - 100;
        t.down(x, z.cy());
        t.move(x + Tools.DISK_TRAVEL / 2, z.cy());
        assertEquals(Tools.NONE, t.move(x, z.cy()));
        assertFalse(t.diskOut);
    }

    @Test public void 取消手勢會回到原位() {
        Tools t = tools(0);
        Tools.Zone z = t.zones[Game.DISK];
        t.down(z.cx() - 100, z.cy());
        t.move(z.cx() + 100, z.cy());
        t.cancel();
        assertEquals(Tools.NONE, t.active);
        assertEquals(0, t.pull, 0);
        assertFalse(t.diskOut);
    }
}

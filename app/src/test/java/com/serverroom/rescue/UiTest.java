package com.serverroom.rescue;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

/** 哪些畫面要放音樂。 */
public class UiTest {
    @Test
    public void 遊戲中和結算時不放音樂() {
        Ui ui = new Ui();
        ui.music = true;
        int[] with = {Ui.TITLE, Ui.MENU, Ui.ABOUT, Ui.BRIEF}, without = {Ui.PLAY, Ui.PAUSED, Ui.RESULT};
        for (int screen : with) { ui.screen = screen; assertEquals("畫面 " + screen, true, ui.wantsMusic()); }
        for (int screen : without) { ui.screen = screen; assertEquals("畫面 " + screen, false, ui.wantsMusic()); }
    }

    @Test
    public void 關掉音樂後每個畫面都安靜() {
        Ui ui = new Ui();
        for (int screen = Ui.TITLE; screen <= Ui.MENU; screen++) { ui.screen = screen; assertFalse(ui.wantsMusic()); }
    }
}

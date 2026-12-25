package com.serverroom.rescue;

/** What the screen shows besides the game itself. */
public final class Ui {
    /** TITLE is the first screen; MENU, behind it, has the levels and settings. */
    public static final int TITLE = 0, PLAY = 1, PAUSED = 2, RESULT = 3, BRIEF = 4, ABOUT = 5, MENU = 6;

    public int screen = TITLE;
    public int level;
    public int round = Game.DEFAULT_ROUND;
    /** Index in Game.PATIENCE. */
    public int patience;
    public boolean hints, sound, music, newBest;
    /** Best score of every level, with the times chosen for it. */
    public final int[] best = new int[Game.LEVELS.length];
    /** The explanation was opened from the menu, not on the way into a round. */
    public boolean helpOnly;
    /** Gestures done correctly on the explanation page. */
    public final boolean[] tried = new boolean[Game.KINDS];
    public float clock;
    public String version = "", developer = "", about = "";

    /** Music plays on every page outside a round. */
    public boolean wantsMusic() { return music && screen != PLAY && screen != PAUSED && screen != RESULT; }
}

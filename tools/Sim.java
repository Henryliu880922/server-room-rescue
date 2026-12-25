import com.serverroom.rescue.Game;
import java.util.*;
/** Bots of different speed play many rounds; prints how hard the game is for each. */
public class Sim {
    /** Seconds the hand needs for a gesture, on top of the time to decide. */
    static final float GESTURE = 0.75f;
    public static void main(String[] a) {
        float[][] bots = {{0.7f,0.02f},{0.9f,0.04f},{1.1f,0.05f},{1.4f,0.06f},{1.8f,0.08f}};
        int round = a.length > 0 ? Integer.parseInt(a[0]) : Game.DEFAULT_ROUND;
        for (int level = 0; level < Game.LEVELS.length; level++) for (float[] b : bots) {
            int n = 1000, win = 0, ended = 0; List<Integer> s = new ArrayList<>(); double t = 0, maxAct = 0;
            for (int k = 0; k < n; k++) {
                Game g = new Game(k, level, Game.LEVELS[level].hintsByDefault, round, 1); Random r = new Random(k + 99); float busy = -1; int target = -1;
                while (!g.over) {
                    g.update(1/60f);
                    if (g.over) break;
                    if (g.selected != target) { target = g.selected; busy = b[0] * (0.7f + 0.6f * r.nextFloat()) * (g.hints ? 0.85f : 1.1f) + GESTURE * (0.8f + 0.5f * r.nextFloat()); }
                    if (target >= 0 && (busy -= 1/60f) <= 0) {
                        int f = g.devices[target].fault, serial = g.devices[target].serial;
                        g.act(r.nextFloat() < b[1] ? (f + 1) % 4 : f, target, serial); target = -2;
                    }
                }
                if (g.time > round + 0.1f || g.lives < 0 || g.lives > 3) throw new AssertionError("bad end state");
                if (g.survived()) win++; s.add(g.score); t += g.time;
            }
            Collections.sort(s);
            System.out.printf("%s reaction %.1fs err %.0f%%: survive %d%%, avg %.0fs, score p10/p50/p90 %d/%d/%d%n", Game.LEVELS[level].name, b[0], b[1]*100, win*100/n, t/n, s.get(n/10), s.get(n/2), s.get(n*9/10));
        }
        // idle player must lose; wrong-tapping must lose
        Game g = new Game(1, 0, true, 120, 1); while (!g.over) g.update(1/60f);
        if (g.survived()) throw new AssertionError(); System.out.printf("idle ends at %.1fs%n", g.time);
    }
}

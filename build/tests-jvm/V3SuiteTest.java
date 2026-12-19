import com.lcs.tapper.ActionHistory;
import com.lcs.tapper.PauseController;
import com.lcs.tapper.human.BezierPath;
import com.lcs.tapper.human.HumanizerPreset;
import com.lcs.tapper.inject.LatencyTracker;

import java.util.Random;

/**
 * Pure-JVM verification suite for v2/v3 modules (run with javac + java, no Gradle required):
 * <pre>
 * javac -d /tmp/tv3 tests-jvm/V3SuiteTest.java \
 *   app/src/main/java/com/lcs/tapper/ActionHistory.java \
 *   app/src/main/java/com/lcs/tapper/PauseController.java \
 *   app/src/main/java/com/lcs/tapper/RunState.java \
 *   app/src/main/java/com/lcs/tapper/human/*.java \
 *   app/src/main/java/com/lcs/tapper/inject/LatencyTracker.java
 * java -cp /tmp/tv3 V3SuiteTest
 * </pre>
 */
public final class V3SuiteTest {
    private static int passed = 0;

    private static void check(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("FAIL: " + msg);
        }
        passed++;
    }

    public static void main(String[] args) {
        // 1. ActionHistory undo/redo
        ActionHistory h = new ActionHistory(3);
        check(!h.canUndo(), "initial undo empty");
        h.record("s1");
        h.record("s2");
        check("s2".equals(h.undo("s3")), "undo returns s2");
        check("s3".equals(h.redo("s2")), "redo returns s3");
        h.record("s3");
        h.record("s4");
        h.record("s5");
        check("s5".equals(h.undo("cur")), "cap keeps latest");

        // 2. PauseController
        PauseController.pause();
        check(PauseController.isPaused(), "paused true");
        PauseController.resume();
        check(!PauseController.isPaused(), "paused false");

        // 3. BezierPath swipe & dwell
        Random rng = new Random(42L);
        BezierPath.Point[] pts = BezierPath.swipe(100, 200, 500, 800, 300, 12, rng);
        check(pts.length == 12, "bezier point count");
        check(Math.abs(pts[0].x - 100f) < 0.01f && Math.abs(pts[0].y - 200f) < 0.01f, "bezier start");
        check(Math.abs(pts[11].x - 500f) < 0.01f && Math.abs(pts[11].y - 800f) < 0.01f, "bezier end");
        check(pts[11].tMs == 300L, "bezier end time");
        long dwell = BezierPath.tapDwellMs(rng);
        check(dwell >= 35L && dwell <= 160L, "dwell bounds");

        // 4. HumanizerPreset cycling
        check(HumanizerPreset.OFF.next() == HumanizerPreset.LIGHT, "preset cycle 1");
        check(HumanizerPreset.ULTRA_CAUTIOUS.next() == HumanizerPreset.OFF, "preset cycle wrap");

        // 5. LatencyTracker summary
        LatencyTracker.reset();
        LatencyTracker.record(10, true);
        LatencyTracker.record(20, true);
        LatencyTracker.record(50, false);
        String sum = LatencyTracker.summary();
        check(sum.contains("ok 2 / fail 1"), "latency summary counts");

        System.out.println("V3SuiteTest PASSED (" + passed + " assertions)");
    }
}

package z;

import android.content.ContextWrapper;
import android.os.SystemClock;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.RunState;
import com.lcs.tapper.TapService;
import com.lcs.tapper.human.Humanizer;
import java.util.List;

/* JADX INFO: renamed from: z.o, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class RunnableC0014o implements Runnable {
    public final /* synthetic */ int a;
    public final /* synthetic */ Object b;
    public final /* synthetic */ Object c;
    public final /* synthetic */ ContextWrapper d;

    public /* synthetic */ RunnableC0014o(ContextWrapper contextWrapper, Object obj, Object obj2, int i) {
        this.a = i;
        this.d = contextWrapper;
        this.b = obj;
        this.c = obj2;
    }

    /*
     * [INTEGRATION] Delay humanisation helper. Given the legacy base delay (ms) for one action, scale
     * it by a per-session draw from {@link Humanizer#nextDelayMs()} so the inter-action cadence is
     * log-normal + AR(1) rather than metronomic. Returns the jittered delay; keeps a hard floor.
     */
    private static long humanDelay(Humanizer h, long base) {
        if (base < 15L) {
            base = 15L;
        }
        if (h == null) {
            return base;
        }
        long med = h.params().currentMedianMs();
        if (med < 40L) {
            med = 40L;
        }
        long d = h.nextDelayMs();
        long scaled = Math.round(base * (d / (double) med));
        return scaled < 15L ? 15L : scaled;
    }

    @Override // java.lang.Runnable
    public final void run() {
        int i = this.a;
        ContextWrapper contextWrapper = this.d;
        boolean z3 = true;
        Object obj = this.c;
        Object obj2 = this.b;
        switch (i) {
            case 0:
                ((InputMethodManager) obj2).showSoftInput((EditText) obj, 2);
                break;
            case 1:
                try {
                    ((InputMethodManager) obj2).showSoftInput((EditText) obj, 2);
                } catch (Throwable unused) {
                    return;
                }
                break;
            case 2:
                try {
                    ((FrameLayout) obj2).removeView((View) obj);
                } catch (Throwable unused2) {
                    return;
                }
                break;
            case 3:
                // ---- RootFloatService tap worker (root service) ----
                RootFloatService rootFloatService = (RootFloatService) contextWrapper;
                // [WAVE9] capture the global stop generation BEFORE initial sleep so a Stop+Start
                // inside the first 220ms cannot let this worker hijack the new run's generation.
                int rootGen = RunState.stopGeneration();
                rootFloatService.sleepQuiet(220L);
                boolean rootCompleted = false;
                int rootPass = 0;
                com.lcs.tapper.inject.InputInjector rootInj = rootFloatService.injector;
                try {
                    if (rootInj != null && rootFloatService.running && RunState.stopGeneration() == rootGen) {
                        rootInj.beginBurst();
                    }
                    while (rootFloatService.running && RunState.stopGeneration() == rootGen) {
                        com.lcs.tapper.PauseController.awaitIfPaused(rootGen);
                        if (!rootFloatService.running || RunState.stopGeneration() != rootGen) {
                            break;
                        }
                        if (com.lcs.tapper.AutoStopController.shouldStop(rootFloatService.tapCount)) {
                            rootFloatService.running = false;
                            rootCompleted = true;
                            break;
                        }
                        boolean rootAny = false;
                        List rootList = (List) obj2;
                        int[] rootCounts = (int[]) obj;
                        for (int ri = 0; ri < rootList.size() && rootFloatService.running
                                && RunState.stopGeneration() == rootGen; ri++) {
                            if (rootCounts[ri] == 0) {
                                continue;
                            }
                            H h = (H) rootList.get(ri);
                            int base = rootFloatService.interval;
                            if (h.f > 0) {
                                base = h.f;
                            }
                            long delayMs = Math.max(base, rootFloatService.minGap(h.a));
                            if (rootFloatService.speedScale > 0.0f) {
                                delayMs = (long) (delayMs / rootFloatService.speedScale);
                            }
                            Humanizer rh = rootFloatService.humanizer;
                            long rDelay = humanDelay(rh, delayMs);
                            long rPause = 0L;
                            boolean rMiss = false;
                            if (rh != null) {
                                rPause = rh.maybePauseMs();
                                rMiss = rh.shouldMiss();
                                rh.drift();
                            }
                            long rExecStartNs = System.nanoTime();
                            // [WAVE9] S4: re-check the stop condition immediately BEFORE injecting, so a
                            // Stop that landed during the previous sleep cannot fire one more action.
                            if (!rMiss && rootFloatService.running && RunState.stopGeneration() == rootGen) {
                                rootFloatService.exec(h);
                            }
                            long rExecMs = (System.nanoTime() - rExecStartNs) / 1_000_000L;
                            int rem = rootCounts[ri];
                            if (rem > 0) {
                                rootCounts[ri] = rem - 1;
                            }
                            long rWait = (rDelay + rPause) - rExecMs;
                            if (rWait > 0L) {
                                rootFloatService.sleepQuiet(rWait);
                            }
                            rootAny = true;
                        }
                        if (!rootAny) {
                            if (RunState.stopGeneration() == rootGen) {
                                rootFloatService.running = false;
                            }
                            rootCompleted = false;
                            break;
                        }
                        rootPass++;
                        rootFloatService.loopPass = rootPass; // [WAVE7] live cycle count for the counter
                        if (rootFloatService.loopTotal > 0 && rootPass >= rootFloatService.loopTotal) {
                            if (RunState.stopGeneration() == rootGen) {
                                rootFloatService.running = false;
                            }
                            rootCompleted = true;
                        }
                    }
                } finally {
                    if (rootInj != null) {
                        rootInj.endBurst();
                    }
                }
                if (RunState.stopGeneration() == rootGen) {
                    rootFloatService.running = false;
                    rootFloatService.ui.post(new RunnableC0004e(this, rootCompleted, 3));
                }
                break;
            case 4:
                try {
                    ((InputMethodManager) obj2).showSoftInput((EditText) obj, 2);
                } catch (Throwable unused4) {
                    return;
                }
                break;
            case 5:
                try {
                    ((FrameLayout) obj2).removeView((View) obj);
                } catch (Throwable unused5) {
                    return;
                }
                break;
            default:
                // ---- TapService tap worker (accessibility service) ----
                TapService tapService = (TapService) contextWrapper;
                // [WAVE9] capture the global stop generation BEFORE initial sleep (see case 3).
                int tapGen = RunState.stopGeneration();
                tapService.sleepQuiet(220L);
                boolean tapCompleted = false;
                int tapPass = 0;
                com.lcs.tapper.inject.InputInjector tapInj = tapService.injector;
                try {
                    if (tapInj != null && tapService.running && RunState.stopGeneration() == tapGen) {
                        tapInj.beginBurst();
                    }
                    while (tapService.running && RunState.stopGeneration() == tapGen) {
                        com.lcs.tapper.PauseController.awaitIfPaused(tapGen);
                        if (!tapService.running || RunState.stopGeneration() != tapGen) {
                            break;
                        }
                        if (com.lcs.tapper.AutoStopController.shouldStop(tapService.tapCount)) {
                            tapService.running = false;
                            tapCompleted = true;
                            break;
                        }
                        boolean tapAny = false;
                        List tapList = (List) obj2;
                        int[] tapCounts = (int[]) obj;
                        for (int ti = 0; ti < tapList.size() && tapService.running
                                && RunState.stopGeneration() == tapGen; ti++) {
                            if (tapCounts[ti] == 0) {
                                continue;
                            }
                            a0 a0Var = (a0) tapList.get(ti);
                            int base = tapService.interval;
                            if (a0Var.f > 0) {
                                base = a0Var.f;
                            }
                            long delayMs = Math.max(base, tapService.minGap(a0Var.a));
                            if (tapService.speedScale > 0.0f) {
                                delayMs = (long) (delayMs / tapService.speedScale);
                            }
                            Humanizer th = tapService.humanizer;
                            long tDelay = humanDelay(th, delayMs);
                            long tPause = 0L;
                            boolean tMiss = false;
                            if (th != null) {
                                tPause = th.maybePauseMs();
                                tMiss = th.shouldMiss();
                                th.drift();
                            }
                            long tExecStartNs = System.nanoTime();
                            // [WAVE9] S4: re-check the stop condition immediately BEFORE injecting.
                            if (!tMiss && tapService.running && RunState.stopGeneration() == tapGen) {
                                tapService.exec(a0Var);
                            }
                            long tExecMs = (System.nanoTime() - tExecStartNs) / 1_000_000L;
                            int rem = tapCounts[ti];
                            if (rem > 0) {
                                tapCounts[ti] = rem - 1;
                            }
                            // B3 fix: one interrupt-aware sleep (stop interrupts it promptly) replaces the
                            // previous Thread.yield() busy-spin, so the worker no longer burns a CPU core.
                            long tWait = (tDelay + tPause) - tExecMs;
                            if (tWait > 0L) {
                                tapService.sleepQuiet(tWait);
                            }
                            tapAny = true;
                        }
                        if (!tapAny) {
                            if (RunState.stopGeneration() == tapGen) {
                                tapService.running = false;
                            }
                            tapCompleted = false;
                            break;
                        }
                        tapPass++;
                        tapService.loopPass = tapPass; // [WAVE7] live cycle count for the counter
                        if (tapService.loopTotal > 0 && tapPass >= tapService.loopTotal) {
                            if (RunState.stopGeneration() == tapGen) {
                                tapService.running = false;
                            }
                            tapCompleted = true;
                        }
                    }
                } finally {
                    if (tapInj != null) {
                        tapInj.endBurst();
                    }
                }
                if (RunState.stopGeneration() == tapGen) {
                    tapService.running = false;
                    tapService.ui.post(new RunnableC0004e(this, tapCompleted, 4));
                }
                break;
        }
    }
}

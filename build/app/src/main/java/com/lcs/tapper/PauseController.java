package com.lcs.tapper;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * [V2] Clean Pause / Resume controller distinct from Stop.
 * Pausing freezes worker execution without clearing tap count, loop pass, or stopGeneration.
 */
public final class PauseController {

    private static final AtomicBoolean PAUSED = new AtomicBoolean(false);
    private static final Object LOCK = new Object();

    private PauseController() {
    }

    public static boolean isPaused() {
        return PAUSED.get();
    }

    public static void pause() {
        PAUSED.set(true);
    }

    public static void resume() {
        synchronized (LOCK) {
            PAUSED.set(false);
            LOCK.notifyAll();
        }
    }

    public static void toggle() {
        if (isPaused()) {
            resume();
        } else {
            pause();
        }
    }

    /** Called by background worker threads between actions; returns promptly on Stop/interrupt. */
    public static void awaitIfPaused(int expectedGen) {
        synchronized (LOCK) {
            while (PAUSED.get() && RunState.stopGeneration() == expectedGen) {
                try {
                    LOCK.wait(250L);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }
}

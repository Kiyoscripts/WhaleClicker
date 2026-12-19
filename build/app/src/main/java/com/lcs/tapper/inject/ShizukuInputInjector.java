package com.lcs.tapper.inject;

import android.content.Context;

/**
 * Shizuku-backed {@link InputInjector} (rootless ADB backend, uid 2000).
 *
 * <p>Runs the same {@code input …} command strings the app already uses on the root path, but
 * through {@link ShizukuShell} instead of {@code su}. Supports a burst mode: call
 * {@link #beginBurst()} before a run of taps so the whole burst shares one persistent shell
 * ({@link ShizukuShell.PersistentShell}) instead of forking a process per tap.</p>
 */
public final class ShizukuInputInjector implements InputInjector {

    private final Context appContext;
    private volatile ShizukuShell.PersistentShell session;

    public ShizukuInputInjector(Context context) {
        this.appContext = context.getApplicationContext();
    }

    @Override
    public Backend backend() {
        return Backend.SHIZUKU;
    }

    @Override
    public boolean isReady() {
        return ShizukuShell.check(appContext).ready;
    }

    @Override
    public String readinessDetail() {
        return ShizukuShell.check(appContext).detail();
    }

    /** Full readiness snapshot (installed / binder / permission / uid==2000 / pre-v11). */
    public ShizukuShell.Readiness readiness() {
        return ShizukuShell.check(appContext);
    }

    @Override
    public synchronized void beginBurst() {
        if (session != null && session.isAlive()) {
            return;
        }
        if (session != null) {
            endBurst();
        }
        if (!isReady()) {
            return;
        }
        try {
            session = new ShizukuShell.PersistentShell();
        } catch (Throwable t) {
            session = null; // fall back to one-shot per command
        }
    }

    @Override
    public synchronized void endBurst() {
        ShizukuShell.PersistentShell s = session;
        session = null;
        if (s != null) {
            try {
                s.close();
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    public boolean tap(int x, int y, long durationMs) {
        if (durationMs > 0) {
            return exec(ShizukuShell.swipeCommand(x, y, x, y, durationMs));
        }
        return exec(ShizukuShell.tapCommand(x, y));
    }

    @Override
    public boolean swipe(int x1, int y1, int x2, int y2, long durationMs) {
        return exec(ShizukuShell.swipeCommand(x1, y1, x2, y2, durationMs));
    }

    @Override
    public boolean key(int keyCode) {
        return exec(ShizukuShell.keyEventCommand(keyCode));
    }

    /**
     * Runs a batch of already-built command lines through one shared process. Use for a burst whose
     * individual timings are not critical (they are issued back-to-back); the caller controls spacing
     * between bursts.
     *
     * @return number of commands accepted
     */
    public int tapBatch(String[] commands, long perCommandTimeoutMs) {
        if (commands == null || commands.length == 0) {
            return 0;
        }
        boolean openedHere = false;
        synchronized (this) {
            if (session == null || !session.isAlive()) {
                beginBurst();
                openedHere = session != null;
            }
        }
        int ok = 0;
        try {
            for (String cmd : commands) {
                if (exec(cmd, perCommandTimeoutMs)) {
                    ok++;
                }
            }
        } finally {
            if (openedHere) {
                endBurst();
            }
        }
        return ok;
    }

    /** Dispose-safe one-shot exec that reuses an open burst session when present. */
    private boolean exec(String command, long timeoutMs) {
        long startNs = System.nanoTime();
        ShizukuShell.PersistentShell s = session;
        if (s != null) {
            ShellResult r = s.exec(command, timeoutMs);
            if (r.ok) {
                boolean ok = r.succeeded();
                LatencyTracker.record((System.nanoTime() - startNs) / 1_000_000L, ok);
                return ok;
            }
            endBurst(); // session poisoned/dead → drop it and retry one-shot
        }
        boolean ok = ShizukuShell.run(command, timeoutMs).succeeded();
        LatencyTracker.record((System.nanoTime() - startNs) / 1_000_000L, ok);
        return ok;
    }

    private boolean exec(String command) {
        return exec(command, ShizukuShell.DEFAULT_TIMEOUT_MS);
    }

    @Override
    public void close() {
        endBurst();
    }
}

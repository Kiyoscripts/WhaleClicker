package com.lcs.tapper.inject;

/**
 * Backend-agnostic input injection for the auto-clicker.
 *
 * <p>Deliberately free of {@code android.*} imports so the contract can be mocked in pure-JVM
 * unit tests; the device-bound work lives in the concrete backends.</p>
 *
 * <p>Three backends exist / are planned:</p>
 * <ul>
 *   <li>{@link Backend#SHIZUKU} &mdash; {@link ShizukuInputInjector}: runs {@code input …} as shell
 *       uid 2000 through Shizuku (rootless, no {@code su}, not visible in the accessibility list).</li>
 *   <li>{@link Backend#ROOT} &mdash; {@link RootInputInjector}: the legacy {@code su -c "input …"}
 *       path (fallback only).</li>
 *   <li>{@link Backend#ACCESSIBILITY} &mdash; {@link AccessibilityInputInjector}: the legacy
 *       {@code dispatchGesture} path (opt-in only; hook must be wired to the live service).</li>
 * </ul>
 */
public interface InputInjector {

    /** Which injection backend an implementation drives. */
    enum Backend {
        SHIZUKU,
        ROOT,
        ACCESSIBILITY,
        NONE
    }

    /** @return the backend this instance drives. */
    Backend backend();

    /** @return {@code true} if this backend can inject right now (non-blocking, never throws). */
    boolean isReady();

    /** @return a human-readable reason when {@link #isReady()} is {@code false}. */
    String readinessDetail();

    /**
     * A single tap.
     *
     * @param durationMs {@code > 0} renders a short press ({@code input swipe x y x y dur}) so the
     *                   event stream carries a dwell; {@code <= 0} renders a bare {@code input tap}.
     * @return {@code true} if the command was accepted.
     */
    boolean tap(int x, int y, long durationMs);

    /** A swipe / drag from (x1,y1) to (x2,y2) over {@code durationMs}. */
    boolean swipe(int x1, int y1, int x2, int y2, long durationMs);

    /** A key event by Android keycode ({@code input keyevent N}). */
    boolean key(int keyCode);

    /**
     * Optional hook: hint that a burst of taps is about to start so the backend may open a single
     * persistent shell and amortise process-spawn cost across the whole burst. Default: no-op.
     */
    default void beginBurst() {
    }

    /** Optional hook: the burst has ended; release burst-scoped resources. Default: no-op. */
    default void endBurst() {
    }

    /** Release any held resources. Idempotent. */
    void close();
}

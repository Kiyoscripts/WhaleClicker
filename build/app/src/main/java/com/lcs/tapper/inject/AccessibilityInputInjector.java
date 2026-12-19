package com.lcs.tapper.inject;

/**
 * Placeholder for the existing accessibility ({@code dispatchGesture}) path.
 *
 * <p>{@code AccessibilityService.dispatchGesture(...)} requires a live AccessibilityService instance,
 * which this backend does not own — the integration step must supply a {@link GestureDispatcher}
 * that forwards to {@code TapService}'s existing gesture code (the single-finger
 * {@code StrokeDescription} tap at {@code TapService.java:3625-3655} and swipe at {@code :3608}).</p>
 *
 * <p>Until a dispatcher is set this backend is never {@link #isReady()} and every call is a no-op, so
 * it is safe to leave wired in. <b>Opt-in only:</b> an enabled accessibility service is the cheapest
 * client-side tell (it appears in {@code ENABLED_ACCESSIBILITY_SERVICES} with no permission), so the
 * default exec mode must remain Shizuku.</p>
 */
public final class AccessibilityInputInjector implements InputInjector {

    /** Bridge the integration step implements over the live AccessibilityService. */
    public interface GestureDispatcher {
        /** @return {@code true} if the gesture was dispatched. */
        boolean tap(int x, int y, long durationMs);

        /** @return {@code true} if the swipe was dispatched. */
        boolean swipe(int x1, int y1, int x2, int y2, long durationMs);
    }

    private volatile GestureDispatcher dispatcher;

    /** Wire the live service here (from {@code TapService.onCreate}/onServiceConnected). */
    public void setDispatcher(GestureDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    @Override
    public Backend backend() {
        return Backend.ACCESSIBILITY;
    }

    @Override
    public boolean isReady() {
        return dispatcher != null;
    }

    @Override
    public String readinessDetail() {
        return dispatcher == null
                ? "accessibility dispatcher not wired (hook unset)"
                : "accessibility dispatcher attached";
    }

    @Override
    public boolean tap(int x, int y, long durationMs) {
        GestureDispatcher d = dispatcher;
        return d != null && d.tap(x, y, durationMs);
    }

    @Override
    public boolean swipe(int x1, int y1, int x2, int y2, long durationMs) {
        GestureDispatcher d = dispatcher;
        return d != null && d.swipe(x1, y1, x2, y2, durationMs);
    }

    @Override
    public boolean key(int keyCode) {
        return false; // accessibility dispatchGesture has no keyevent equivalent here
    }

    @Override
    public void close() {
        dispatcher = null;
    }
}

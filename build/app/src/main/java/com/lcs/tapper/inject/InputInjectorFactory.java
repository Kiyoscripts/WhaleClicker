package com.lcs.tapper.inject;

import android.content.Context;

/**
 * Chooses an {@link InputInjector} backend by readiness and user preference.
 *
 * <p><b>[WAVE4] Rootless build.</b> Root has been removed from the runtime path: no preference
 * resolves to {@link RootInputInjector} any more. {@link Preference#AUTO} resolves
 * <b>Shizuku → Accessibility</b> (never root). {@link Preference#ROOT} is kept only for
 * preference-value compatibility and is treated as {@link Preference#SHIZUKU} — an existing
 * {@code injectMode==2} pref therefore never strands the user on the (now-unreachable) {@code su}
 * backend. {@link RootInputInjector} remains in the tree for reference but is not constructed by
 * this factory.</p>
 *
 * <p>Probing the Shizuku backend is cheap and safe (no {@code su}); the factory may be called off
 * the UI thread.</p>
 */
public final class InputInjectorFactory {

    /** Backend selection preference. */
    public enum Preference {
        /** Shizuku if ready, else accessibility (dispatcher to be wired). Never root. */
        AUTO,
        /** Force Shizuku (even if not ready — the caller shows a readiness prompt). */
        SHIZUKU,
        /**
         * Legacy value, retained for {@code injectMode} compatibility. <b>No longer selects root</b>:
         * it is treated exactly like {@link #SHIZUKU} (Shizuku → accessibility).
         */
        ROOT,
        /** Force accessibility (opt-in; requires the dispatcher hook). */
        ACCESSIBILITY
    }

    private InputInjectorFactory() {
    }

    /**
     * Builds an injector.
     *
     * @param context    any context (application context is derived)
     * @param preference the desired backend
     */
    public static InputInjector create(Context context, Preference preference) {
        Preference pref = preference == null ? Preference.AUTO : preference;
        switch (pref) {
            case ACCESSIBILITY:
                return new AccessibilityInputInjector();
            case SHIZUKU:
            case ROOT: // [WAVE4] legacy value: root removed, fall through to Shizuku
            case AUTO:
            default:
                ShizukuInputInjector shizuku = new ShizukuInputInjector(context);
                if (shizuku.isReady()) {
                    return shizuku;
                }
                // [WAVE4] Root is NOT a fallback any more. Drop straight to accessibility; the
                // caller must wire the dispatcher for it to inject (and on a Shizuku-only device
                // the caller should instead prompt the user to start/authorise Shizuku).
                return new AccessibilityInputInjector();
        }
    }

    /** Convenience: {@link Preference#AUTO}. */
    public static InputInjector create(Context context) {
        return create(context, Preference.AUTO);
    }
}

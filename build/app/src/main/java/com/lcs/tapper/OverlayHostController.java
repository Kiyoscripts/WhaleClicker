package com.lcs.tapper;

import com.lcs.tapper.inject.InputInjectorFactory;

/**
 * [V3] Shared contract separating host-specific differences between {@link RootFloatService}
 * ({@code TYPE_APPLICATION_OVERLAY}) and {@link TapService} ({@code TYPE_ACCESSIBILITY_OVERLAY})
 * to enable incremental deduplication of the ~4,000 shared UI/worker lines.
 */
public interface OverlayHostController {
    /** WindowManager layout type (2038 = application overlay, 2032 = accessibility overlay). */
    int windowType();

    /** Human-readable host name for logging and RunState diagnostics. */
    String hostName();

    /** Legacy injectMode mapping policy. */
    InputInjectorFactory.Preference mapLegacyInjectMode(int mode);

    /** Start clicking run on this host. */
    void startRun();

    /** Stop clicking run on this host. */
    void stopRun();

    /** Perform clean full teardown (user pressed Close). */
    void closeApp();
}

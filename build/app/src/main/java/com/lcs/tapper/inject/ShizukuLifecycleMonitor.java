package com.lcs.tapper.inject;

import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;

import rikka.shizuku.Shizuku;

/**
 * [V3] Registers Shizuku binder + permission listeners once per process so the UI and
 * overlay hosts react immediately when Shizuku starts, stops, or grants permission.
 */
public final class ShizukuLifecycleMonitor {

    public interface Callback {
        void onShizukuChanged(boolean available, boolean permissionGranted);
    }

    private static volatile boolean registered = false;
    private static volatile Callback callback;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static final Shizuku.OnBinderReceivedListener BINDER_RECEIVED = () -> notifyCallback();
    private static final Shizuku.OnBinderDeadListener BINDER_DEAD = () -> notifyCallback();
    private static final Shizuku.OnRequestPermissionResultListener PERM_RESULT = (code, grant) -> {
        boolean granted = grant == PackageManager.PERMISSION_GRANTED;
        Callback cb = callback;
        if (cb != null) {
            MAIN.post(() -> cb.onShizukuChanged(ShizukuShell.isBinderRunning(), granted));
        }
    };

    private ShizukuLifecycleMonitor() {
    }

    public static synchronized void register(Callback cb) {
        callback = cb;
        if (registered) {
            return;
        }
        try {
            Shizuku.addBinderReceivedListenerSticky(BINDER_RECEIVED);
            Shizuku.addBinderDeadListener(BINDER_DEAD);
            Shizuku.addRequestPermissionResultListener(PERM_RESULT);
            registered = true;
        } catch (Throwable ignored) {
        }
    }

    public static synchronized void unregister() {
        callback = null;
        if (!registered) {
            return;
        }
        try {
            Shizuku.removeBinderReceivedListener(BINDER_RECEIVED);
            Shizuku.removeBinderDeadListener(BINDER_DEAD);
            Shizuku.removeRequestPermissionResultListener(PERM_RESULT);
        } catch (Throwable ignored) {
        }
        registered = false;
    }

    private static void notifyCallback() {
        Callback cb = callback;
        if (cb == null) {
            return;
        }
        boolean alive = ShizukuShell.isBinderRunning();
        boolean granted = alive && ShizukuShell.isPermissionGranted();
        MAIN.post(() -> cb.onShizukuChanged(alive, granted));
    }
}

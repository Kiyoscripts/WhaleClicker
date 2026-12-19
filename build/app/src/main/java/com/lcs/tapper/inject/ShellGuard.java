package com.lcs.tapper.inject;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.io.File;

/**
 * [WAVE5] Shizuku-backed background watchdog ("ShellGuard").
 *
 * <p>This ROM kills background app processes aggressively (lmkd/ROM sweep), so a foreground
 * service alone does not survive. Because we hold Shizuku (adb backend, uid 2000 = shell) we can
 * keep a tiny <b>detached</b> shell loop alive <em>outside</em> our own process; when our process
 * disappears the loop relaunches it through the one component the shell may start — the exported
 * {@link com.lcs.tapper.MainActivity} with the {@code watchdog} extra, which starts the overlay
 * host and {@code finish()}es without drawing UI.</p>
 *
 * <p>The loop it installs:</p>
 * <pre>
 * while [ -f "&lt;sentinel&gt;" ]; do
 *   pidof com.lcs.tapper &gt;/dev/null 2&gt;&amp;1 || \
 *     am start -n com.lcs.tapper/.MainActivity --ez watchdog 1 &gt;/dev/null 2&gt;&amp;1
 *   sleep 5
 * done
 * </pre>
 *
 * <p>It is launched fully detached:
 * {@code nohup sh -c '&lt;loop&gt;' >/dev/null 2>&1 & echo $! > <pidfile>}, so it outlives the
 * short-lived {@code sh -c} that Shizuku spawns for us. The loop stops the moment the
 * <b>sentinel file</b> is gone; we also kill the recorded pid on disable. Both the sentinel and the
 * pid file live in the app's own external files dir (both the app and the shell uid can read/write
 * it).</p>
 *
 * <p>Everything is guarded: with no Shizuku ({@link ShizukuShell#check} not ready) the whole class
 * is a silent no-op and never throws.</p>
 */
public final class ShellGuard {

    /** Pref (in the shared "tap" file) that persists the user's watchdog toggle. */
    public static final String KEY_ENABLED = "shizukuWatchdog";

    /**
     * [WAVE10] Pref (in the shared "tap" file) recording that the user explicitly pressed "Close the
     * clicker". While set, every automatic revival path (sticky restart, onTaskRemoved alarm, the
     * shell watchdog relaunch) must refuse to bring the app/UI back. Cleared only on an explicit
     * launch (the launcher intent), never by the watchdog's silent revive intent.
     */
    public static final String KEY_USER_CLOSED = "userClosed";

    public static final String SENTINEL_NAME = "watchdog.enabled";
    public static final String PID_NAME = "watchdog.pid";

    /** Fallback dir that the shell uid can always use when external storage is unavailable. */
    private static final String TMP_DIR = "/data/local/tmp";
    private static final String TMP_SENTINEL = TMP_DIR + "/whale_clicker_watchdog.enabled";
    private static final String TMP_PID = TMP_DIR + "/whale_clicker_watchdog.pid";

    /** Guards arm()/disarm() against racing during Close or rapid toggle. */
    private static final Object GUARD_LOCK = new Object();

    private ShellGuard() {
        // static utility
    }

    // ---------------------------------------------------------------------------------------------
    // Paths
    // ---------------------------------------------------------------------------------------------

    private static File externalDir(Context ctx) {
        try {
            return ctx.getExternalFilesDir(null);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String sentinelPath(Context ctx) {
        File dir = externalDir(ctx);
        return dir == null ? TMP_SENTINEL : new File(dir, SENTINEL_NAME).getAbsolutePath();
    }

    private static String pidPath(Context ctx) {
        File dir = externalDir(ctx);
        return dir == null ? TMP_PID : new File(dir, PID_NAME).getAbsolutePath();
    }

    // ---------------------------------------------------------------------------------------------
    // Toggle state (persisted in the shared "tap" prefs)
    // ---------------------------------------------------------------------------------------------

    public static boolean isEnabled(Context ctx) {
        try {
            return ctx.getSharedPreferences("tap", Context.MODE_PRIVATE)
                    .getBoolean(KEY_ENABLED, false);
        } catch (Throwable t) {
            return false;
        }
    }

    private static void putEnabled(Context ctx, boolean enabled) {
        try {
            SharedPreferences sp = ctx.getSharedPreferences("tap", Context.MODE_PRIVATE);
            sp.edit().putBoolean(KEY_ENABLED, enabled).apply();
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------------------------------------
    // [WAVE10] Explicit-close flag (shared with both overlay hosts + MainActivity)
    // ---------------------------------------------------------------------------------------------

    /**
     * True when the user pressed "Close the clicker" and has not explicitly reopened the app since.
     * Every automatic revival path (sticky restart, onTaskRemoved alarm, watchdog relaunch) must bail
     * while this is true; only an explicit launcher launch clears it.
     */
    public static boolean isUserClosed(Context ctx) {
        try {
            return ctx.getSharedPreferences("tap", Context.MODE_PRIVATE)
                    .getBoolean(KEY_USER_CLOSED, false);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Persist (true) or clear (false) the explicit-close flag synchronously before teardown. */
    public static void setUserClosed(Context ctx, boolean closed) {
        try {
            SharedPreferences sp = ctx.getSharedPreferences("tap", Context.MODE_PRIVATE);
            sp.edit().putBoolean(KEY_USER_CLOSED, closed).commit();
        } catch (Throwable ignored) {
        }
    }

    /**
     * Persists the toggle and (de)installs the shell loop on a background thread. Silent no-op when
     * Shizuku is not ready (disabling still removes the sentinel/pid locally).
     */
    public static void setEnabled(final Context ctx, final boolean enabled) {
        putEnabled(ctx, enabled);
        final Context app = ctx.getApplicationContext();
        Thread t = new Thread(() -> {
            try {
                if (enabled) {
                    arm(app);
                } else {
                    disarm(app);
                }
            } catch (Throwable ignored) {
            }
        }, "shell-guard");
        t.setDaemon(true);
        t.start();
    }

    /** Idempotently installs the loop if it is not already alive. No-op without Shizuku. */
    public static void arm(Context ctx) {
        synchronized (GUARD_LOCK) {
        // [WAVE10] Never arm while the user has explicitly closed the app - the loop would relaunch it.
        if (isUserClosed(ctx)) {
            Log.i("WhaleGuard", "ShellGuard.arm: refused - userClosed is set");
            return;
        }
        if (!ready(ctx)) {
            return;
        }
        String sentinel = sentinelPath(ctx);
        String pid = pidPath(ctx);
        // Ensure the sentinel exists. The app writes its own external dir directly; the shell-side
        // touch additionally covers the /data/local/tmp fallback (the app cannot create files there).
        try {
            new File(sentinel).createNewFile();
        } catch (Throwable ignored) {
        }
        ShizukuShell.run("touch \"" + sentinel + "\"", 2000);

        // Already armed? (pid file present and its process alive)
        if (isAlive(pid)) {
            Log.i("WhaleGuard", "ShellGuard.arm: already alive (pidfile=" + pid + ")");
            return;
        }

        String loop = "while [ -f \"" + sentinel + "\" ]; do "
                + "pidof com.lcs.tapper >/dev/null 2>&1 || "
                + "am start -n com.lcs.tapper/.MainActivity --ez watchdog true >/dev/null 2>&1; "
                + "sleep 5; done";
        String cmd = "rm -f \"" + pid + "\"; "
                + "nohup sh -c '" + loop + "' >/dev/null 2>&1 & "
                + "echo $! > \"" + pid + "\"";
        ShellResult launch = ShizukuShell.run(cmd, 5000);
        Log.i("WhaleGuard", "ShellGuard.arm: launched loop sentinel=" + sentinel + " pidfile=" + pid
                + " -> " + launch);

        // Best-effort ROM keep-alive commands (exist on most AOSP-derived ROMs; ignore failures).
        try {
            ShizukuShell.run("cmd deviceidle whitelist +" + ctx.getPackageName(), 3000);
        } catch (Throwable ignored) {
        }
        try {
            ShizukuShell.run("cmd activity set-standby-bucket " + ctx.getPackageName() + " active", 3000);
        } catch (Throwable ignored) {
        }
        }
    }

    /** Removes the sentinel, kills the loop by pid and clears the state. Safe without Shizuku. */
    public static void disarm(Context ctx) {
        synchronized (GUARD_LOCK) {
        String sentinel = sentinelPath(ctx);
        String pid = pidPath(ctx);
        // App-side removal (works for the external-files-dir case).
        try {
            new File(sentinel).delete();
        } catch (Throwable ignored) {
        }
        try {
            new File(pid).delete();
        } catch (Throwable ignored) {
        }
        if (!ready(ctx)) {
            return;
        }
        ShellResult r = ShizukuShell.run("if [ -f \"" + pid + "\" ]; then kill $(cat \"" + pid + "\") 2>/dev/null; fi; "
                + "rm -f \"" + pid + "\" \"" + sentinel + "\"", 3000);
        Log.i("WhaleGuard", "ShellGuard.disarm: sentinel+pid removed -> " + r);
        }
    }

    /** @return {@code true} when the loop is currently alive (queried through the shell). */
    public static boolean isRunning(Context ctx) {
        if (!ready(ctx)) {
            return false;
        }
        return isAlive(pidPath(ctx));
    }

    private static boolean isAlive(String pid) {
        try {
            ShellResult r = ShizukuShell.run(
                    "if [ -f \"" + pid + "\" ] && kill -0 $(cat \"" + pid + "\") 2>/dev/null; "
                            + "then echo ALIVE; else echo DEAD; fi", 3000);
            return r != null && r.stdout != null && r.stdout.contains("ALIVE");
        } catch (Throwable t) {
            return false;
        }
    }

    /** @return true when Shizuku is ready to run shell commands as uid 2000. */
    public static boolean ready(Context ctx) {
        try {
            return ShizukuShell.check(ctx).ready;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Re-arms the loop on launch when the toggle is on (idempotent). */
    public static void rearmIfEnabled(Context ctx) {
        try {
            if (isEnabled(ctx)) {
                final Context app = ctx.getApplicationContext();
                Thread t = new Thread(() -> {
                    try {
                        arm(app);
                    } catch (Throwable ignored) {
                    }
                }, "shell-guard-rearm");
                t.setDaemon(true);
                t.start();
            }
        } catch (Throwable ignored) {
        }
    }
}

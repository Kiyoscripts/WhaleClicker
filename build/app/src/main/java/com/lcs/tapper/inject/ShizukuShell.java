package com.lcs.tapper.inject;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.IBinder;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import moe.shizuku.server.IRemoteProcess;
import moe.shizuku.server.IShizukuService;
import rikka.shizuku.Shizuku;
import rikka.shizuku.ShizukuBinderWrapper;

/**
 * Rootless shell execution through Shizuku (ADB / wireless-debugging backend, uid 2000).
 *
 * <p>This is the core of the Shizuku injection path. It runs one-shot {@code /system/bin/sh -c …}
 * commands and, for bursts, keeps a single persistent {@code sh} alive and drives it with a
 * line + sentinel protocol so a whole burst of taps shares one process.</p>
 *
 * <h2>Why the reflection (IMPORTANT — read before changing)</h2>
 * <p>The design report assumed {@code Shizuku.newProcess(String[],String[],String)} is public. In the
 * pinned {@code dev.rikka.shizuku:api:13.1.5} it is in fact <b>{@code private static}</b> (verified
 * against the published source: "planned to be removed from Shizuku API 14"). We therefore reach it
 * reflectively. This is legal and stable: {@code rikka.shizuku.Shizuku} is an ordinary app-classpath
 * library class, not a hidden platform API, so {@code setAccessible(true)} is unaffected by the
 * hidden-API restrictions. If the method ever disappears we transparently fall back to the fully
 * public route ({@code Shizuku.getBinder()} → {@link ShizukuBinderWrapper} →
 * {@code IShizukuService.newProcess}) via {@link RemoteProcessAdapter}.</p>
 *
 * <h2>Completion detection (IMPORTANT)</h2>
 * <p>{@link rikka.shizuku.ShizukuRemoteProcess} extends {@link Process} but overrides only the
 * <b>no-arg</b> {@code waitFor()}, and adds {@code waitForTimeout(long, TimeUnit)} / {@code alive()}.
 * It does <b>not</b> override the JDK {@code Process.waitFor(long, TimeUnit)} overload, whose default
 * implementation polls {@code exitValue()} in a loop — unreliable here because
 * {@code ShizukuRemoteProcess.exitValue()} delegates to the remote stub. We therefore detect
 * completion by draining stdout to EOF and signalling a {@link CountDownLatch}, with a timed await
 * and a fallback to {@code alive()} before declaring a timeout.</p>
 *
 * <p>All readiness helpers are defensive: every {@code Shizuku.*} call is wrapped so that an absent
 * / stopped Shizuku never throws and never blocks the caller.</p>
 */
public final class ShizukuShell {

    /** The uid Shizuku uses for its ADB (rootless) backend. Sui/root backends report uid 0. */
    public static final int SHELL_UID = 2000;

    /** The Shizuku manager package (== {@code ShizukuProvider.MANAGER_APPLICATION_ID}). */
    public static final String MANAGER_PACKAGE = "moe.shizuku.privileged.api";

    /** Authority suffix the app's {@code <provider>} must use: {@code ${applicationId}.shizuku}. */
    public static final String PROVIDER_AUTHORITY_SUFFIX = ".shizuku";

    /** Default per-command timeout. {@code input} returns in tens of ms; 2 s is generous headroom. */
    public static final long DEFAULT_TIMEOUT_MS = 2000L;

    private ShizukuShell() {
        // static utility
    }

    // ---------------------------------------------------------------------------------------------
    // Command builders (deliverable 2: input tap / input swipe / input keyevent)
    // ---------------------------------------------------------------------------------------------

    /** Builds the {@code input tap x y} command line. */
    public static String tapCommand(int x, int y) {
        return "input tap " + x + " " + y;
    }

    /** Builds the {@code input swipe x1 y1 x2 y2 duration} command line. */
    public static String swipeCommand(int x1, int y1, int x2, int y2, long durationMs) {
        return "input swipe " + x1 + " " + y1 + " " + x2 + " " + y2 + " " + durationMs;
    }

    /** Builds the {@code input keyevent N} command line. */
    public static String keyEventCommand(int keyCode) {
        return "input keyevent " + keyCode;
    }

    // ---------------------------------------------------------------------------------------------
    // One-shot execution (deliverable 2)
    // ---------------------------------------------------------------------------------------------

    /** Runs {@code input tap x y} through Shizuku. @return {@code true} on acceptance. */
    public static boolean tap(int x, int y) {
        return run(tapCommand(x, y), DEFAULT_TIMEOUT_MS).ok;
    }

    /** Runs {@code input swipe x1 y1 x2 y2 dur} through Shizuku. @return {@code true} on acceptance. */
    public static boolean swipe(int x1, int y1, int x2, int y2, long durationMs) {
        return run(swipeCommand(x1, y1, x2, y2, durationMs), DEFAULT_TIMEOUT_MS).ok;
    }

    /** Runs {@code input keyevent N} through Shizuku. @return {@code true} on acceptance. */
    public static boolean keyEvent(int keyCode) {
        return run(keyEventCommand(keyCode), DEFAULT_TIMEOUT_MS).ok;
    }

    /**
     * Runs an arbitrary shell command line as {@code /system/bin/sh -c <cmd>} through Shizuku.
     * Never throws; returns a {@link ShellResult} describing success / failure / timeout.
     */
    public static ShellResult run(String cmd, long timeoutMs) {
        return run(new String[]{"/system/bin/sh", "-c", cmd}, timeoutMs, cmd);
    }

    /**
     * Runs an explicit argv through Shizuku. Never throws.
     *
     * @param argv       command + args (e.g. {@code {"/system/bin/sh","-c","input tap 1 2"}})
     * @param timeoutMs  wall-clock budget for the command
     * @param label      human-readable label stored in the result
     */
    public static ShellResult run(String[] argv, long timeoutMs, String label) {
        if (!isBinderRunning()) {
            return ShellResult.failure(label, -1, "Shizuku binder not running");
        }
        if (!isPermissionGranted()) {
            return ShellResult.failure(label, -1, "Shizuku permission not granted");
        }
        Process proc;
        try {
            proc = start(argv, null, null);
        } catch (Throwable t) {
            return ShellResult.failure(label, -1, "start failed: " + t);
        }
        return drain(proc, timeoutMs, label);
    }

    // ---------------------------------------------------------------------------------------------
    // Process start: reflection on Shizuku.newProcess, with the public binder-wrapper fallback
    // ---------------------------------------------------------------------------------------------

    private static volatile Method NEW_PROCESS;
    private static volatile boolean NEW_PROCESS_RESOLVED;

    private static Method resolveNewProcess() {
        if (!NEW_PROCESS_RESOLVED) {
            synchronized (ShizukuShell.class) {
                if (!NEW_PROCESS_RESOLVED) {
                    Method m;
                    try {
                        m = Shizuku.class.getDeclaredMethod(
                                "newProcess", String[].class, String[].class, String.class);
                        m.setAccessible(true);
                    } catch (Throwable t) {
                        m = null; // removed/changed in this version → use the public fallback
                    }
                    NEW_PROCESS = m;
                    NEW_PROCESS_RESOLVED = true;
                }
            }
        }
        return NEW_PROCESS;
    }

    /**
     * Starts a remote process as shell. Primary path reflects the (private) {@code Shizuku.newProcess}
     * to obtain a real {@link rikka.shizuku.ShizukuRemoteProcess}; the fallback uses the public
     * binder-wrapper route and adapts {@link IRemoteProcess} to a {@link Process}.
     *
     * @throws Exception if neither route is available
     */
    public static Process start(String[] cmd, String[] env, String dir) throws Exception {
        Method m = resolveNewProcess();
        if (m != null) {
            try {
                Object p = m.invoke(null, (Object) cmd, env, dir);
                if (p instanceof Process) {
                    return (Process) p;
                }
            } catch (InvocationTargetException ite) {
                Throwable cause = ite.getCause();
                if (cause instanceof Exception) {
                    throw (Exception) cause;
                }
                throw ite;
            } catch (IllegalAccessException ignored) {
                // fall through to the public route
            }
        }

        IBinder binder = Shizuku.getBinder();
        if (binder == null) {
            throw new IllegalStateException("Shizuku binder not available");
        }
        IShizukuService service = IShizukuService.Stub.asInterface(new ShizukuBinderWrapper(binder));
        IRemoteProcess remote = service.newProcess(cmd, env, dir);
        return new RemoteProcessAdapter(remote);
    }

    // ---------------------------------------------------------------------------------------------
    // Stream draining + completion detection (deliverable 2 core)
    // ---------------------------------------------------------------------------------------------

    private static ShellResult drain(Process proc, long timeoutMs, String label) {
        final StringBuilder out = new StringBuilder();
        final StringBuilder err = new StringBuilder();
        final CountDownLatch done = new CountDownLatch(1);

        Thread outThread = new Thread(() -> {
            try (InputStream is = proc.getInputStream()) {
                copy(is, out);
            } catch (Throwable ignored) {
                // stream closed / remote died; EOF edge still counts as "done writing"
            } finally {
                done.countDown();
            }
        }, "shizuku-stdout");
        outThread.setDaemon(true);

        Thread errThread = new Thread(() -> {
            try (InputStream es = proc.getErrorStream()) {
                copy(es, err);
            } catch (Throwable ignored) {
            }
        }, "shizuku-stderr");
        errThread.setDaemon(true);

        outThread.start();
        errThread.start();

        boolean finished;
        try {
            finished = done.await(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            finished = false;
        }

        if (finished) {
            int exit = safeExitValue(proc);
            return ShellResult.success(label, exit, out.toString(), err.toString());
        }

        // Timed out on the latch. Fall back to ShizukuRemoteProcess.alive() (reflective) before
        // declaring failure — the process may simply be slow to surface EOF.
        Boolean alive = invokeAlive(proc);
        if (alive != null && !alive) {
            return ShellResult.success(label, safeExitValue(proc), out.toString(), err.toString());
        }
        try {
            proc.destroy();
        } catch (Throwable ignored) {
        }
        return ShellResult.timeout(label, out.toString(), err.toString());
    }

    private static int safeExitValue(Process proc) {
        try {
            return proc.exitValue();
        } catch (Throwable t) {
            return -1;
        }
    }

    private static void copy(InputStream is, StringBuilder sb) throws IOException {
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) != -1) {
            sb.append(new String(buf, 0, n, StandardCharsets.UTF_8));
        }
    }

    private static volatile Method ALIVE_METHOD;
    private static volatile boolean ALIVE_RESOLVED;

    private static Method resolveAlive() {
        if (!ALIVE_RESOLVED) {
            synchronized (ShizukuShell.class) {
                if (!ALIVE_RESOLVED) {
                    Method m;
                    try {
                        Class<?> cls = Class.forName("rikka.shizuku.ShizukuRemoteProcess");
                        m = cls.getMethod("alive");
                        m.setAccessible(true);
                    } catch (Throwable t) {
                        m = null;
                    }
                    ALIVE_METHOD = m;
                    ALIVE_RESOLVED = true;
                }
            }
        }
        return ALIVE_METHOD;
    }

    private static Boolean invokeAlive(Process proc) {
        Method m = resolveAlive();
        if (m == null || !m.getDeclaringClass().isInstance(proc)) {
            return null;
        }
        try {
            return (Boolean) m.invoke(proc);
        } catch (Throwable t) {
            return null;
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Readiness / availability (deliverable 3) — all defensive, never throw
    // ---------------------------------------------------------------------------------------------

    /** @return {@code true} if the Shizuku manager package is visible/installed (needs the &lt;queries&gt;). */
    public static boolean isInstalled(Context ctx) {
        if (ctx == null) {
            return false;
        }
        try {
            ctx.getApplicationContext()
                    .getPackageManager()
                    .getPackageInfo(MANAGER_PACKAGE, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    /** @return {@code true} if the Shizuku binder is alive (server running). Safe when absent. */
    public static boolean isBinderRunning() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    /** @return {@code true} if we hold {@code moe.shizuku.manager.permission.API_V23}. Safe when absent. */
    public static boolean isPermissionGranted() {
        try {
            return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    /** @return the remote uid, or {@code -1} when unavailable. Safe when absent. */
    public static int getUid() {
        try {
            return Shizuku.getUid();
        } catch (Throwable t) {
            return -1;
        }
    }

    /** @return {@code true} when the remote service runs as shell (uid 2000) — the ADB backend. */
    public static boolean isShellUid() {
        return getUid() == SHELL_UID;
    }

    /** @return {@code true} on the ancient pre-v11 Shizuku protocol. Safe when absent. */
    public static boolean isPreV11() {
        try {
            return Shizuku.isPreV11();
        } catch (Throwable t) {
            return true; // unknown ⇒ treat as not-injectable
        }
    }

    /** Requests the Shizuku runtime permission. No-op (never throws) if the binder is absent. */
    public static boolean requestPermission(int requestCode) {
        if (!isBinderRunning()) {
            return false;
        }
        try {
            Shizuku.requestPermission(requestCode);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Aggregated readiness snapshot (pure data; safe to compute anytime). */
    public static Readiness check(Context ctx) {
        Readiness r = new Readiness();
        r.installed = isInstalled(ctx);
        r.binderRunning = isBinderRunning();
        r.permissionGranted = r.binderRunning && isPermissionGranted();
        r.uid = r.binderRunning ? getUid() : -1;
        r.shellUid = r.uid == SHELL_UID || r.uid == 0;
        r.preV11 = r.binderRunning && isPreV11();
        r.ready = r.binderRunning && r.permissionGranted && r.shellUid && !r.preV11;
        return r;
    }

    /** Immutable-ish readiness snapshot: installed / binder / permission / shell-uid / pre-v11. */
    public static final class Readiness {
        public boolean installed;
        public boolean binderRunning;
        public boolean permissionGranted;
        public boolean shellUid;
        public boolean preV11;
        public boolean ready;
        public int uid = -1;

        /** @return {@code true} iff every gate passed (the injector should check this before injecting). */
        public boolean injectable() {
            return ready;
        }

        public String detail() {
            if (ready) {
                return "Shizuku ready (uid=" + uid + ")";
            }
            StringBuilder sb = new StringBuilder("Shizuku not ready:");
            sb.append(" installed=").append(installed);
            sb.append(" binder=").append(binderRunning);
            sb.append(" permission=").append(permissionGranted);
            sb.append(" uid=").append(uid).append("(need ").append(SHELL_UID).append(")");
            if (preV11) {
                sb.append(" preV11=true");
            }
            return sb.toString();
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Persistent shell for bursts (throttling: one process serves a whole burst)
    // ---------------------------------------------------------------------------------------------

    /**
     * A single long-lived {@code /system/bin/sh} used to amortise process-spawn cost across a burst of
     * taps (TWOM needs fast repeated taps; a fresh {@code sh} per tap costs tens of ms).
     *
     * <p>Protocol: write {@code <cmd>\n echo __SHIZUKU_DONE_<id>__$?\n}, then read stdout lines until
     * the sentinel line appears; the exit code is the suffix after the sentinel. This is a
     * request/response round-trip over one process. Trade-off: one shared process is much faster,
     * but a poisoned shell (e.g. a command that hangs) must be torn down and rebuilt — callers
     * should recreate the session on timeout.</p>
     */
    public static final class PersistentShell implements Closeable {

        private static final String DONE_PREFIX = "__SHIZUKU_DONE_";
        private static final String EOF_MARK = "\u0000__SHIZUKU_EOF__";

        private final Process proc;
        private final BufferedWriter stdin;
        private final BlockingQueue<String> lines = new LinkedBlockingQueue<>();
        private final AtomicLong token = new AtomicLong();
        private volatile boolean closed;

        public PersistentShell() throws Exception {
            proc = start(new String[]{"/system/bin/sh"}, null, null);
            stdin = new BufferedWriter(new OutputStreamWriter(proc.getOutputStream(), StandardCharsets.UTF_8));

            Thread outReader = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        lines.offer(line);
                    }
                } catch (Throwable ignored) {
                } finally {
                    lines.offer(EOF_MARK);
                }
            }, "shizuku-shell-out");
            outReader.setDaemon(true);
            outReader.start();

            Thread errDrain = new Thread(() -> {
                try (InputStream es = proc.getErrorStream()) {
                    byte[] buf = new byte[1024];
                    while (es.read(buf) != -1) {
                        // discard; callers get stdout-derived results
                    }
                } catch (Throwable ignored) {
                }
            }, "shizuku-shell-err");
            errDrain.setDaemon(true);
            errDrain.start();
        }

        /** @return {@code true} while the underlying shell has not hit EOF / been closed. */
        public boolean isAlive() {
            return !closed;
        }

        /** Sends one command and waits for its sentinel-terminated reply. Never throws. */
        public synchronized ShellResult exec(String cmd, long timeoutMs) {
            if (closed) {
                return ShellResult.failure(cmd, -1, "persistent shell closed");
            }
            long id = token.incrementAndGet();
            String sentinel = DONE_PREFIX + id + "__";
            try {
                stdin.write(cmd);
                stdin.write("\n");
                stdin.write("echo " + sentinel + "$?");
                stdin.write("\n");
                stdin.flush();
            } catch (IOException e) {
                closed = true;
                return ShellResult.failure(cmd, -1, "write failed: " + e);
            }

            StringBuilder out = new StringBuilder();
            long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
            try {
                while (true) {
                    long remaining = deadline - System.nanoTime();
                    if (remaining <= 0) {
                        close();
                        return ShellResult.timeout(cmd, out.toString(), "");
                    }
                    String line = lines.poll(remaining, TimeUnit.NANOSECONDS);
                    if (line == null) {
                        close();
                        return ShellResult.timeout(cmd, out.toString(), "");
                    }
                    if (EOF_MARK.equals(line)) {
                        closed = true;
                        return ShellResult.failure(cmd, -1, "persistent shell EOF");
                    }
                    if (line.startsWith(sentinel)) {
                        int exit = parseExitCode(line, sentinel);
                        return ShellResult.success(cmd, exit, out.toString(), "");
                    }
                    out.append(line).append('\n');
                }
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return ShellResult.failure(cmd, -1, "interrupted");
            }
        }

        private static int parseExitCode(String line, String sentinel) {
            int idx = line.indexOf(sentinel);
            if (idx < 0) {
                return -1;
            }
            try {
                return Integer.parseInt(line.substring(idx + sentinel.length()).trim());
            } catch (NumberFormatException e) {
                return -1;
            }
        }

        @Override
        public synchronized void close() {
            closed = true;
            try {
                stdin.close();
            } catch (Throwable ignored) {
            }
            try {
                proc.getInputStream().close();
            } catch (Throwable ignored) {
            }
            try {
                proc.getErrorStream().close();
            } catch (Throwable ignored) {
            }
            try {
                proc.destroy();
            } catch (Throwable ignored) {
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Public-route fallback: adapt IRemoteProcess to java.lang.Process
    // ---------------------------------------------------------------------------------------------

    /**
     * Adapts the public-API {@link IRemoteProcess} (returned by
     * {@code IShizukuService.newProcess}) to {@link Process}, used only when the reflective
     * {@code Shizuku.newProcess} route is unavailable.
     */
    static final class RemoteProcessAdapter extends Process {

        private final IRemoteProcess remote;

        RemoteProcessAdapter(IRemoteProcess remote) {
            this.remote = remote;
        }

        @Override
        public java.io.OutputStream getOutputStream() {
            try {
                return new android.os.ParcelFileDescriptor.AutoCloseOutputStream(remote.getOutputStream());
            } catch (android.os.RemoteException e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        public java.io.InputStream getInputStream() {
            try {
                return new android.os.ParcelFileDescriptor.AutoCloseInputStream(remote.getInputStream());
            } catch (android.os.RemoteException e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        public java.io.InputStream getErrorStream() {
            try {
                return new android.os.ParcelFileDescriptor.AutoCloseInputStream(remote.getErrorStream());
            } catch (android.os.RemoteException e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        public int waitFor() throws InterruptedException {
            try {
                return remote.waitFor();
            } catch (android.os.RemoteException e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        public int exitValue() {
            try {
                return remote.exitValue();
            } catch (android.os.RemoteException e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        public void destroy() {
            try {
                remote.destroy();
            } catch (android.os.RemoteException e) {
                throw new RuntimeException(e);
            }
        }
    }
}

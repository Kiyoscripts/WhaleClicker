package com.lcs.tapper;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * [WAVE9] Global, authoritative run state shared by BOTH overlay hosts
 * ({@link RootFloatService} and {@link TapService}).
 *
 * <p>Why this exists: each host owns its own {@code running} flag, worker thread and strip. When both
 * hosts are alive at once (for example the accessibility service is enabled in system settings AND the
 * Shizuku host is also running), the strip the user presses Stop on can belong to the host that is NOT
 * running, so the other host keeps tapping — this is the "Stop clicker in panel doesn't work" report.
 * Both hosts register here; the strip's button state and action are derived from {@link #isAnyRunning()},
 * and one Stop press calls {@link #requestStopAll()}, which clears every live host.
 *
 * <p>A monotonically increasing {@link #stopGeneration()} is captured by a worker when its run starts
 * and re-checked on every iteration, so a run also aborts if a host's own {@code running} flag was left
 * stale ("belt and braces"). Pure Java — no Android dependency, safe to load from any host.
 */
public final class RunState {

    /** Implemented by each overlay host so the registry can query and stop it. */
    public interface Host {
        /** The host's own {@code running} flag. */
        boolean hostIsRunning();

        /** Clear this host's run immediately (flag + worker). MUST NOT call back into RunState. */
        void hostStop();

        /** Short name for logging, e.g. {@code "RootFloatService"}. */
        String hostName();
    }

    private static final List<WeakReference<Host>> HOSTS = new ArrayList<>();
    private static int stopGeneration = 0;
    private static long lastStopMs = 0L;

    private RunState() {
    }

    /** Register (or refresh) a live host. Dead entries are pruned as a side effect. */
    public static synchronized void register(Host host) {
        if (host == null) {
            return;
        }
        Iterator<WeakReference<Host>> it = HOSTS.iterator();
        while (it.hasNext()) {
            Host h = it.next().get();
            if (h == null || h == host) {
                it.remove();
            }
        }
        HOSTS.add(new WeakReference<>(host));
    }

    /** Remove a host (called from its onDestroy). Also prunes dead entries. */
    public static synchronized void unregister(Host host) {
        Iterator<WeakReference<Host>> it = HOSTS.iterator();
        while (it.hasNext()) {
            Host h = it.next().get();
            if (h == null || h == host) {
                it.remove();
            }
        }
    }

    /** True when ANY registered live host is running. */
    public static synchronized boolean isAnyRunning() {
        return !liveHostsRunning().isEmpty();
    }

    /** Comma-separated names of the hosts currently running, or {@code "-"} when none. */
    public static synchronized String runningHosts() {
        List<Host> running = liveHostsRunning();
        if (running.isEmpty()) {
            return "-";
        }
        StringBuilder sb = new StringBuilder();
        for (Host h : running) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(h.hostName());
        }
        return sb.toString();
    }

    /**
     * Mark ONE global stop and ask EVERY registered live host to clear its run. Returns the names of
     * the hosts that were running (i.e. actually stopped), or {@code "-"} when none were. Idempotent —
     * calling it while nothing runs only bumps the generation so any in-flight worker still aborts.
     */
    public static String requestStopAll() {
        List<Host> live;
        List<Host> running;
        synchronized (RunState.class) {
            stopGeneration++;
            lastStopMs = System.currentTimeMillis();
            live = liveHosts();
            running = new ArrayList<>();
            for (Host h : live) {
                if (h.hostIsRunning()) {
                    running.add(h);
                }
            }
        }
        StringBuilder stopped = new StringBuilder();
        for (Host h : running) {
            if (stopped.length() > 0) {
                stopped.append(',');
            }
            stopped.append(h.hostName());
        }
        // Stop outside the lock; hostStop() never calls back into RunState, so there is no recursion.
        for (Host h : live) {
            try {
                h.hostStop();
            } catch (Throwable ignored) {
            }
        }
        return stopped.length() == 0 ? "-" : stopped.toString();
    }

    /** The current global stop generation; a worker aborts when it differs from the one it captured. */
    public static synchronized int stopGeneration() {
        return stopGeneration;
    }

    /** Wall-clock time (ms) of the last global stop, for logs. */
    public static synchronized long lastStopMs() {
        return lastStopMs;
    }

    /** {@code "tap-worker/RUNNABLE"} for logs; {@code "none"} when there is no worker. */
    public static String workerState(Thread t) {
        if (t == null) {
            return "none";
        }
        String name = t.getName();
        return (name == null ? "?" : name) + "/" + t.getState();
    }

    private static List<Host> liveHosts() {
        List<Host> out = new ArrayList<>();
        Iterator<WeakReference<Host>> it = HOSTS.iterator();
        while (it.hasNext()) {
            Host h = it.next().get();
            if (h == null) {
                it.remove();
            } else {
                out.add(h);
            }
        }
        return out;
    }

    private static List<Host> liveHostsRunning() {
        List<Host> out = new ArrayList<>();
        for (Host h : liveHosts()) {
            if (h.hostIsRunning()) {
                out.add(h);
            }
        }
        return out;
    }
}

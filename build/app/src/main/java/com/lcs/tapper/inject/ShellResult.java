package com.lcs.tapper.inject;

/** Result of running one shell command through an injection backend. */
public final class ShellResult {

    /** True when the command ran to completion (exit code may still be non-zero). */
    public final boolean ok;
    /** True when the command did not finish inside the timeout and was destroyed. */
    public final boolean timedOut;
    /** Process exit code, or {@code -1} when unknown / not finished. */
    public final int exitCode;
    /** The command that was run (for logging). */
    public final String command;
    public final String stdout;
    public final String stderr;
    /** Non-null only on structural failure (not ready / start failed / timeout). */
    public final String error;

    private ShellResult(boolean ok, boolean timedOut, int exitCode, String command,
                        String stdout, String stderr, String error) {
        this.ok = ok;
        this.timedOut = timedOut;
        this.exitCode = exitCode;
        this.command = command;
        this.stdout = stdout == null ? "" : stdout;
        this.stderr = stderr == null ? "" : stderr;
        this.error = error;
    }

    public static ShellResult success(String command, int exitCode, String stdout, String stderr) {
        return new ShellResult(true, false, exitCode, command, stdout, stderr, null);
    }

    public static ShellResult failure(String command, int exitCode, String error) {
        return new ShellResult(false, false, exitCode, command, "", "", error);
    }

    public static ShellResult timeout(String command, String stdout, String stderr) {
        return new ShellResult(false, true, -1, command, stdout, stderr, "timeout");
    }

    /** True when the command ran to completion with exit code 0. */
    public boolean succeeded() {
        return ok && exitCode == 0;
    }

    @Override
    public String toString() {
        return "ShellResult{ok=" + ok + ", exit=" + exitCode + ", timedOut=" + timedOut
                + ", cmd='" + command + "'"
                + (error != null ? ", error='" + error + "'" : "")
                + (!stderr.isEmpty() ? ", stderr='" + stderr + "'" : "")
                + "}";
    }
}

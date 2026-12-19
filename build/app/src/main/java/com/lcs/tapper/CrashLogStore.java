package com.lcs.tapper;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * [V2] Rolling crash & diagnostic log store with 1-tap share export (no ADB needed).
 * Caps file size at 128 KB (keeps latest tail).
 */
public final class CrashLogStore {

    private static final String FILE_NAME = "whale_diag.log";
    private static final long MAX_BYTES = 128L * 1024L;
    private static volatile boolean installed = false;

    private CrashLogStore() {
    }

    public static synchronized void install(final Context ctx) {
        if (installed) {
            return;
        }
        installed = true;
        final Context app = ctx.getApplicationContext();
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            StringWriter sw = new StringWriter();
            e.printStackTrace(new PrintWriter(sw));
            append(app, "CRASH [" + t.getName() + "]\n" + sw.toString());
            if (prev != null) {
                prev.uncaughtException(t, e);
            }
        });
    }

    public static synchronized void append(Context ctx, String message) {
        try {
            File f = logFile(ctx);
            if (f == null) {
                return;
            }
            if (f.exists() && f.length() > MAX_BYTES) {
                f.delete();
            }
            String ts = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
            String line = "[" + ts + "] " + message + "\n";
            try (FileOutputStream fos = new FileOutputStream(f, true)) {
                fos.write(line.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Throwable t) {
            Log.w("WhaleLog", "append failed: " + t);
        }
    }

    public static String readAll(Context ctx) {
        try {
            File f = logFile(ctx);
            if (f == null || !f.exists()) {
                return "No crashes or diagnostic events recorded.";
            }
            byte[] data = new byte[(int) Math.min(f.length(), MAX_BYTES)];
            try (java.io.FileInputStream fis = new java.io.FileInputStream(f)) {
                int read = fis.read(data);
                return read > 0 ? new String(data, 0, read, StandardCharsets.UTF_8) : "(empty)";
            }
        } catch (Throwable t) {
            return "Unable to read log: " + t.getMessage();
        }
    }

    public static void share(Context ctx) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "Whale Clicker Diagnostic Log");
        send.putExtra(Intent.EXTRA_TEXT, readAll(ctx));
        send.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ctx.startActivity(Intent.createChooser(send, "Share diagnostic log"));
    }

    private static File logFile(Context ctx) {
        File dir = ctx.getExternalFilesDir(null);
        return dir != null ? new File(dir, FILE_NAME) : new File(ctx.getFilesDir(), FILE_NAME);
    }
}

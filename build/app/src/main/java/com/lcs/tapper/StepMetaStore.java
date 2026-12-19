package com.lcs.tapper;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

/**
 * [V3] Non-breaking sidecar metadata for individual action steps (step name/note, custom dwell ms,
 * custom jitter px, random delay min/max ms) stored separately from the canonical {@code @2;}
 * blob so legacy profiles remain 100% compatible.
 */
public final class StepMetaStore {

    private static final String PREF_KEY = "stepMetaJson";

    private StepMetaStore() {
    }

    public static final class Meta {
        public final String note;
        public final int dwellMs;
        public final int jitterPx;
        public final int delayMinMs;
        public final int delayMaxMs;

        public Meta(String note, int dwellMs, int jitterPx, int delayMinMs, int delayMaxMs) {
            this.note = note == null ? "" : note;
            this.dwellMs = Math.max(0, dwellMs);
            this.jitterPx = Math.max(0, jitterPx);
            this.delayMinMs = Math.max(0, delayMinMs);
            this.delayMaxMs = Math.max(this.delayMinMs, delayMaxMs);
        }
    }

    public static void put(Context ctx, int stepIndex, Meta meta) {
        if (stepIndex < 0 || meta == null) {
            return;
        }
        try {
            SharedPreferences sp = ctx.getSharedPreferences("tap", Context.MODE_PRIVATE);
            JSONObject root = new JSONObject(sp.getString(PREF_KEY, "{}"));
            JSONObject item = new JSONObject();
            item.put("note", meta.note);
            item.put("dwellMs", meta.dwellMs);
            item.put("jitterPx", meta.jitterPx);
            item.put("delayMinMs", meta.delayMinMs);
            item.put("delayMaxMs", meta.delayMaxMs);
            root.put(String.valueOf(stepIndex), item);
            sp.edit().putString(PREF_KEY, root.toString()).apply();
        } catch (Throwable ignored) {
        }
    }

    public static Meta get(Context ctx, int stepIndex) {
        if (stepIndex < 0) {
            return null;
        }
        try {
            SharedPreferences sp = ctx.getSharedPreferences("tap", Context.MODE_PRIVATE);
            JSONObject root = new JSONObject(sp.getString(PREF_KEY, "{}"));
            JSONObject item = root.optJSONObject(String.valueOf(stepIndex));
            if (item == null) {
                return null;
            }
            return new Meta(
                    item.optString("note", ""),
                    item.optInt("dwellMs", 0),
                    item.optInt("jitterPx", 0),
                    item.optInt("delayMinMs", 0),
                    item.optInt("delayMaxMs", 0)
            );
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void clear(Context ctx) {
        ctx.getSharedPreferences("tap", Context.MODE_PRIVATE).edit().remove(PREF_KEY).apply();
    }
}

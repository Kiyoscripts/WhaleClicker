package com.lcs.tapper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * [V3] Human-readable Macro Script JSON parser supporting:
 * {@code tap}, {@code swipe}, {@code wait}, {@code long_press}, and {@code keyevent}.
 */
public final class MacroScriptCodec {

    private MacroScriptCodec() {
    }

    public static final class Step {
        public final String op;
        public final int x;
        public final int y;
        public final int x2;
        public final int y2;
        public final int durationMs;
        public final int delayMs;
        public final int keyCode;

        public Step(String op, int x, int y, int x2, int y2, int durationMs, int delayMs, int keyCode) {
            this.op = op;
            this.x = x;
            this.y = y;
            this.x2 = x2;
            this.y2 = y2;
            this.durationMs = durationMs;
            this.delayMs = delayMs;
            this.keyCode = keyCode;
        }
    }

    public static List<Step> parse(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        JSONArray arr = root.optJSONArray("steps");
        List<Step> out = new ArrayList<>();
        if (arr == null) {
            return out;
        }
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) {
                continue;
            }
            String op = o.optString("op", "tap").trim().toLowerCase();
            out.add(new Step(
                    op,
                    o.optInt("x", 0),
                    o.optInt("y", 0),
                    o.optInt("x2", 0),
                    o.optInt("y2", 0),
                    Math.max(0, o.optInt("durationMs", 80)),
                    Math.max(0, o.optInt("delayMs", 300)),
                    o.optInt("keyCode", 0)
            ));
        }
        return out;
    }

    /** Convert supported script steps directly into a canonical {@link ProfileCodec} {@code @2;} blob. */
    public static String toProfileBlob(List<Step> steps) {
        if (steps == null || steps.isEmpty()) {
            return "";
        }
        StringBuilder body = new StringBuilder();
        int n = 0;
        for (Step s : steps) {
            int type;
            if ("swipe".equals(s.op)) {
                type = 1;
            } else if ("long_press".equals(s.op)) {
                type = 3;
            } else if ("tap".equals(s.op)) {
                type = 0;
            } else {
                continue;
            }
            if (n > 0) {
                body.append(';');
            }
            body.append(ProfileCodec.encodeEntry(
                    type, s.x, s.y, s.x2, s.y2,
                    s.delayMs, 0, s.durationMs, 0, ""
            ));
            n++;
        }
        return n == 0 ? "" : ProfileCodec.versioned(body.toString());
    }
}

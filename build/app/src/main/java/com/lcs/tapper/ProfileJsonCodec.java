package com.lcs.tapper;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Clean JSON export/import codec for Whale Clicker profiles ({@code prof_*}) and recorded combos
 * ({@code rec_*}), backed by the canonical {@link ProfileCodec} {@code @2;} format.
 *
 * <p>Uses only {@code org.json} (bundled in Android SDK — zero new dependencies) and rejects
 * unsafe delimiter characters ({@code |}, {@code #}, {@code ;}) and the reserved name
 * {@code "names"} so imported profiles can never corrupt the SharedPreferences index.</p>
 */
public final class ProfileJsonCodec {

    public static final int SCHEMA_VERSION = 1;
    private static final String PREFS_NAME = "tap";

    private ProfileJsonCodec() {
    }

    /** Returns true if a profile/combo name is safe to store in the {@code |}-delimited index. */
    public static boolean isSafeName(String name) {
        if (name == null) {
            return false;
        }
        String trimmed = name.trim();
        if (trimmed.isEmpty() || trimmed.length() > 64) {
            return false;
        }
        if ("names".equalsIgnoreCase(trimmed)) {
            return false;
        }
        return trimmed.indexOf('|') < 0
                && trimmed.indexOf('#') < 0
                && trimmed.indexOf(';') < 0;
    }

    /** Export all saved profiles and recorded combos from SharedPreferences into pretty JSON. */
    public static String exportAll(Context ctx) throws JSONException {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONObject root = new JSONObject();
        root.put("schema", SCHEMA_VERSION);
        root.put("format", ProfileCodec.FORMAT_VERSION);

        JSONArray profiles = new JSONArray();
        for (String name : splitNames(sp.getString("prof_names", ""))) {
            String blob = sp.getString("prof_" + name, "");
            List<ProfileCodec.Action> acts = ProfileCodec.decode(blob);
            if (acts.isEmpty()) {
                continue;
            }
            JSONObject obj = new JSONObject();
            obj.put("name", name);
            obj.put("actions", encodeActions(acts));
            profiles.put(obj);
        }
        root.put("profiles", profiles);

        JSONArray recordings = new JSONArray();
        for (String name : splitNames(sp.getString("rec_names", ""))) {
            String raw = sp.getString("rec_" + name, "");
            String[] parts = raw.split("#", 3);
            if (parts.length < 3) {
                continue;
            }
            float scale = 1.0f;
            int loop = 0;
            try {
                scale = Float.parseFloat(parts[0]);
            } catch (NumberFormatException ignored) {
            }
            try {
                loop = Integer.parseInt(parts[1]);
            } catch (NumberFormatException ignored) {
            }
            List<ProfileCodec.Action> acts = ProfileCodec.decode(parts[2]);
            if (acts.isEmpty()) {
                continue;
            }
            JSONObject obj = new JSONObject();
            obj.put("name", name);
            obj.put("scale", scale);
            obj.put("loop", loop);
            obj.put("actions", encodeActions(acts));
            recordings.put(obj);
        }
        root.put("recordings", recordings);
        return root.toString(2);
    }

    /**
     * Import profiles and recordings from a JSON export string into SharedPreferences.
     * Skips invalid entries without throwing partial corruption.
     *
     * @return number of profiles + recordings successfully imported.
     */
    public static int importAll(Context ctx, String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor ed = sp.edit();

        List<String> profNames = splitNames(sp.getString("prof_names", ""));
        List<String> recNames = splitNames(sp.getString("rec_names", ""));
        int imported = 0;

        JSONArray profiles = root.optJSONArray("profiles");
        if (profiles != null) {
            for (int i = 0; i < profiles.length(); i++) {
                JSONObject obj = profiles.optJSONObject(i);
                if (obj == null) {
                    continue;
                }
                String name = obj.optString("name", "").trim();
                JSONArray actions = obj.optJSONArray("actions");
                if (!isSafeName(name) || actions == null || actions.length() == 0) {
                    continue;
                }
                String blob = decodeActionsToBlob(actions);
                if (blob.isEmpty()) {
                    continue;
                }
                ed.putString("prof_" + name, blob);
                if (!profNames.contains(name)) {
                    profNames.add(name);
                }
                imported++;
            }
        }

        JSONArray recordings = root.optJSONArray("recordings");
        if (recordings != null) {
            for (int i = 0; i < recordings.length(); i++) {
                JSONObject obj = recordings.optJSONObject(i);
                if (obj == null) {
                    continue;
                }
                String name = obj.optString("name", "").trim();
                JSONArray actions = obj.optJSONArray("actions");
                if (!isSafeName(name) || actions == null || actions.length() == 0) {
                    continue;
                }
                double scale = obj.optDouble("scale", 1.0);
                if (!(scale > 0.0) || Double.isNaN(scale) || Double.isInfinite(scale)) {
                    scale = 1.0;
                }
                int loop = Math.max(0, obj.optInt("loop", 0));
                String blob = decodeActionsToBlob(actions);
                if (blob.isEmpty()) {
                    continue;
                }
                ed.putString("rec_" + name, scale + "#" + loop + "#" + blob);
                if (!recNames.contains(name)) {
                    recNames.add(name);
                }
                imported++;
            }
        }

        if (imported > 0) {
            ed.putString("prof_names", joinNames(profNames));
            ed.putString("rec_names", joinNames(recNames));
            ed.apply();
        }
        return imported;
    }

    private static JSONArray encodeActions(List<ProfileCodec.Action> acts) throws JSONException {
        JSONArray arr = new JSONArray();
        for (ProfileCodec.Action a : acts) {
            JSONObject o = new JSONObject();
            o.put("type", a.type());
            o.put("x", a.x());
            o.put("y", a.y());
            o.put("x2", a.x2());
            o.put("y2", a.y2());
            o.put("interval", a.interval());
            o.put("count", a.count());
            o.put("touch", a.touch());
            o.put("jitter", a.jitter());
            o.put("keyword", a.keyword == null ? "" : a.keyword);
            arr.put(o);
        }
        return arr;
    }

    private static String decodeActionsToBlob(JSONArray actions) {
        StringBuilder body = new StringBuilder();
        int count = 0;
        for (int i = 0; i < actions.length(); i++) {
            JSONObject o = actions.optJSONObject(i);
            if (o == null) {
                continue;
            }
            if (count > 0) {
                body.append(';');
            }
            body.append(ProfileCodec.encodeEntry(
                    o.optInt("type", 0),
                    o.optInt("x", 0),
                    o.optInt("y", 0),
                    o.optInt("x2", 0),
                    o.optInt("y2", 0),
                    Math.max(0, o.optInt("interval", 500)),
                    Math.max(0, o.optInt("count", 0)),
                    Math.max(0, o.optInt("touch", 80)),
                    Math.max(0, o.optInt("jitter", 0)),
                    o.optString("keyword", "")
            ));
            count++;
        }
        return count == 0 ? "" : ProfileCodec.versioned(body.toString());
    }

    private static List<String> splitNames(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            return out;
        }
        for (String part : raw.split("\\|")) {
            if (!part.isEmpty() && !out.contains(part)) {
                out.add(part);
            }
        }
        return out;
    }

    private static String joinNames(List<String> names) {
        if (names.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String n : names) {
            sb.append(n).append('|');
        }
        return sb.toString();
    }
}

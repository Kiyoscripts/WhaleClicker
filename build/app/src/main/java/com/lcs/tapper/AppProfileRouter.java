package com.lcs.tapper;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * [V3] Per-app profile router (auto-show sidebar / auto-switch profile by foreground package).
 * Stored in SharedPreferences {@code tap} as JSON map {@code packageName -> profileName}.
 */
public final class AppProfileRouter {

    public static final String PREF_MAP = "appProfileMapJson";
    public static final String PREF_AUTO_HIDE = "appAutoHideSidebar";

    private AppProfileRouter() {
    }

    public static boolean isAutoHideEnabled(Context ctx) {
        return ctx.getSharedPreferences("tap", Context.MODE_PRIVATE)
                .getBoolean(PREF_AUTO_HIDE, false);
    }

    public static void setAutoHideEnabled(Context ctx, boolean enabled) {
        ctx.getSharedPreferences("tap", Context.MODE_PRIVATE)
                .edit().putBoolean(PREF_AUTO_HIDE, enabled).apply();
    }

    public static void bind(Context ctx, String packageName, String profileName) {
        if (packageName == null || packageName.trim().isEmpty() || !ProfileJsonCodec.isSafeName(profileName)) {
            return;
        }
        try {
            SharedPreferences sp = ctx.getSharedPreferences("tap", Context.MODE_PRIVATE);
            JSONObject obj = new JSONObject(sp.getString(PREF_MAP, "{}"));
            obj.put(packageName.trim(), profileName.trim());
            sp.edit().putString(PREF_MAP, obj.toString()).apply();
        } catch (Throwable ignored) {
        }
    }

    public static void unbind(Context ctx, String packageName) {
        if (packageName == null) {
            return;
        }
        try {
            SharedPreferences sp = ctx.getSharedPreferences("tap", Context.MODE_PRIVATE);
            JSONObject obj = new JSONObject(sp.getString(PREF_MAP, "{}"));
            obj.remove(packageName.trim());
            sp.edit().putString(PREF_MAP, obj.toString()).apply();
        } catch (Throwable ignored) {
        }
    }

    public static String profileForPackage(Context ctx, String packageName) {
        if (packageName == null) {
            return null;
        }
        try {
            SharedPreferences sp = ctx.getSharedPreferences("tap", Context.MODE_PRIVATE);
            JSONObject obj = new JSONObject(sp.getString(PREF_MAP, "{}"));
            String val = obj.optString(packageName.trim(), "");
            return val.isEmpty() ? null : val;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static Map<String, String> allBindings(Context ctx) {
        try {
            SharedPreferences sp = ctx.getSharedPreferences("tap", Context.MODE_PRIVATE);
            JSONObject obj = new JSONObject(sp.getString(PREF_MAP, "{}"));
            Map<String, String> out = new HashMap<>();
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                out.put(k, obj.optString(k, ""));
            }
            return out;
        } catch (Throwable ignored) {
            return Collections.emptyMap();
        }
    }
}

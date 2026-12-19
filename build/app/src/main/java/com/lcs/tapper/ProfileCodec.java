package com.lcs.tapper;

import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * [WAVE5] Single canonical (de)serialiser for the action lists stored in the {@code tap}
 * SharedPreferences ({@code acts}, {@code prof_<name>}, and the body of {@code rec_<name>}).
 *
 * <h2>Why this class exists (bug B5 / B12)</h2>
 * <p>Before WAVE5 the two services disagreed on the on-disk format: the accessibility
 * {@link TapService} wrote <b>10</b> comma fields per action (9 ints + a Base64 keyword), while
 * {@link RootFloatService} wrote <b>9</b>, and the two readers accepted different field counts
 * (9/7/5 vs 10/9/7/5). A profile saved from one host was therefore silently truncated — or worse,
 * a malformed entry fell through the {@code if/else} chain and re-added a stale object (B12).</p>
 *
 * <p>WAVE5 unifies on ONE format: every entry is <b>10</b> comma fields
 * (<code>a,b,c,d,e,f,g,h,i,base64(keyword)</code>) and every stored blob is prefixed with a version
 * tag ({@link #VERSION_TAG} = <code>@2;</code>). Both readers go through {@link #decode(String)},
 * which is deliberately tolerant: it accepts the tagged form, the untagged legacy 9-field form and
 * the older 7/5-field forms, skips any entry whose field count is outside that set (never falling
 * through to a stale object), and never throws on a truncated/partial write.</p>
 *
 * <p>Field order matches the obfuscated action classes {@code z.a0} / {@code z.H}:
 * type, x1, y1, x2, y2, interval, count, touch, jitter, keyword.</p>
 */
public final class ProfileCodec {

    /** Current on-disk format version. */
    public static final int FORMAT_VERSION = 2;

    /** Leading marker written at the head of every actions blob (before the first entry). */
    public static final String VERSION_TAG = "@" + FORMAT_VERSION + ";";

    /** Field counts the legacy readers accepted; kept so old profiles still load. */
    private static final int[] ACCEPTED = {10, 9, 7, 5};

    private ProfileCodec() {
        // static utility
    }

    /** One decoded action: nine ints (same order as {@code z.a0}/{@code z.H}) + an optional keyword. */
    public static final class Action {
        public final int[] v = new int[9];
        /** keyword text (accessibility only); may be {@code null}. */
        public String keyword;

        /** Convenience accessors mirroring the obfuscated field names. */
        public int type() { return v[0]; }
        public int x()    { return v[1]; }
        public int y()    { return v[2]; }
        public int x2()   { return v[3]; }
        public int y2()   { return v[4]; }
        public int interval() { return v[5]; }
        public int count()    { return v[6]; }
        public int touch()    { return v[7]; }
        public int jitter()   { return v[8]; }
    }

    /** Serialises one action to the canonical 10-field form (no trailing separator). */
    public static String encodeEntry(int a, int b, int c, int d, int e, int f, int g, int h, int i,
                                     String keyword) {
        String kw = keyword == null ? "" : keyword;
        StringBuilder sb = new StringBuilder(64);
        sb.append(a).append(',')
          .append(b).append(',')
          .append(c).append(',')
          .append(d).append(',')
          .append(e).append(',')
          .append(f).append(',')
          .append(g).append(',')
          .append(h).append(',')
          .append(i).append(',')
          .append(Base64.encodeToString(kw.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP));
        return sb.toString();
    }

    /** Wraps an already-joined {@code ;}-separated body with the version tag. */
    public static String versioned(String body) {
        return VERSION_TAG + (body == null ? "" : body);
    }

    /** Returns the body with any leading version tag stripped (accepts {@code @<n>;}). */
    public static String body(String raw) {
        if (raw == null || raw.length() == 0) {
            return "";
        }
        if (raw.charAt(0) == '@') {
            int semi = raw.indexOf(';');
            if (semi > 0 && semi <= 8) {
                return raw.substring(semi + 1);
            }
        }
        return raw; // legacy blob: no version tag
    }

    private static boolean accepted(int len) {
        for (int a : ACCEPTED) {
            if (a == len) {
                return true;
            }
        }
        return false;
    }

    /** Tolerant action count (B5/B12): counts only well-formed entries, ignores the version tag. */
    public static int count(String raw) {
        String b = body(raw);
        if (b.length() == 0) {
            return 0;
        }
        int n = 0;
        for (String entry : b.split(";")) {
            if (entry.length() == 0) {
                continue;
            }
            if (accepted(entry.split(",", -1).length)) {
                n++;
            }
        }
        return n;
    }

    /**
     * Tolerant decode. Accepts tagged ({@code @2;…}) and legacy untagged blobs, any of the 10/9/7/5
     * field variants, skips malformed entries, never throws.
     */
    public static List<Action> decode(String raw) {
        List<Action> out = new ArrayList<>();
        String b = body(raw);
        if (b.length() == 0) {
            return out;
        }
        for (String entry : b.split(";")) {
            if (entry.length() == 0) {
                continue;
            }
            String[] p = entry.split(",", -1);
            int len = p.length;
            if (!accepted(len)) {
                continue; // B12: skip — never reuse a previous/partial object
            }
            try {
                Action act = new Action();
                for (int k = 0; k < len && k < 9; k++) {
                    act.v[k] = Integer.parseInt(p[k].trim());
                }
                if (len == 10) {
                    if (p[9].isEmpty()) {
                        act.keyword = "";
                    } else {
                        try {
                            act.keyword = new String(Base64.decode(p[9], Base64.NO_WRAP), StandardCharsets.UTF_8);
                        } catch (Throwable ignored) {
                            act.keyword = "";
                        }
                    }
                }
                out.add(act);
            } catch (NumberFormatException ignored) {
                // malformed numeric field → skip this entry, keep the rest
            }
        }
        return out;
    }
}

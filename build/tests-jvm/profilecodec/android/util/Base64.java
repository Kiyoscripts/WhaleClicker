package android.util;

/** Minimal JVM stand-in for android.util.Base64 — only what ProfileCodec uses (NO_WRAP). */
public final class Base64 {
    public static final int DEFAULT = 0;
    public static final int NO_PADDING = 1;
    public static final int NO_WRAP = 2;
    public static final int URL_SAFE = 8;

    public static String encodeToString(byte[] input, int flags) {
        return java.util.Base64.getEncoder().encodeToString(input);
    }

    public static byte[] decode(String str, int flags) {
        return java.util.Base64.getDecoder().decode(str.trim());
    }

    public static byte[] encode(byte[] input, int flags) {
        return encodeToString(input, flags).getBytes();
    }

    public static byte[] decode(byte[] input, int flags) {
        return decode(new String(input), flags);
    }
}

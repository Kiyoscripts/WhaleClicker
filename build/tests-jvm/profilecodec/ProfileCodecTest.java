import com.lcs.tapper.ProfileCodec;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * JVM harness that runs the SHIPPED com.lcs.tapper.ProfileCodec (compiled from
 * app/src/main/java/com/lcs/tapper/ProfileCodec.java, with a Base64 shim) against the REAL
 * profile strings pulled from the device's shared_prefs/tap.xml.
 *
 * Usage: java -cp out ProfileCodecTest <path-to-tap.xml>
 */
public final class ProfileCodecTest {

    private static int failures = 0;

    public static void main(String[] args) throws Exception {
        String xmlPath = args.length > 0 ? args[0] : "prefs.xml";
        String xml = new String(Files.readAllBytes(Paths.get(xmlPath)), "UTF-8");

        String acts = pref(xml, "acts");
        String rec1 = pref(xml, "rec_Combo1");
        String rec2 = pref(xml, "rec_Combo2");

        System.out.println("== device strings ==");
        System.out.println("acts       len=" + acts.length());
        System.out.println("rec_Combo1 = " + rec1);
        System.out.println("rec_Combo2 len=" + rec2.length());

        // rec_* body is everything after the 2nd '#'
        String body1 = afterSecondHash(rec1);
        String body2 = afterSecondHash(rec2);

        System.out.println("== B5: legacy (untagged, 9-field) profiles must load losslessly ==");
        check("count(acts) == 19", ProfileCodec.count(acts), 19);
        check("count(rec_Combo1 body) == 9", ProfileCodec.count(body1), 9);
        check("count(rec_Combo2 body) == 19", ProfileCodec.count(body2), 19);
        check("decode(rec_Combo1 body).size() == 9", ProfileCodec.decode(body1).size(), 9);
        check("decode(acts).size() == 19", ProfileCodec.decode(acts).size(), 19);

        // first entry of Combo1 must be exactly 0,1282,549,0,0,2008,1,58,0
        ProfileCodec.Action a0 = ProfileCodec.decode(body1).get(0);
        check("Combo1[0].type", a0.v[0], 0);
        check("Combo1[0].x", a0.v[1], 1282);
        check("Combo1[0].y", a0.v[2], 549);
        check("Combo1[0].interval", a0.v[5], 2008);
        check("Combo1[0].count", a0.v[6], 1);
        check("Combo1[0].touch", a0.v[7], 58);
        check("Combo1[0].jitter", a0.v[8], 0);

        System.out.println("== round-trip: canonical 10-field version-tagged blob ==");
        String e1 = ProfileCodec.encodeEntry(0, 111, 222, 0, 0, 500, 1, 60, 3, "Hello");
        String e2 = ProfileCodec.encodeEntry(1, 10, 20, 30, 40, 300, 2, 80, 0, null);
        String blob = ProfileCodec.versioned(e1 + ";" + e2 + ";");
        System.out.println("blob = " + blob);
        List<ProfileCodec.Action> rt = ProfileCodec.decode(blob);
        check("round-trip size == 2", rt.size(), 2);
        check("round-trip[0].keyword == Hello", "Hello".equals(rt.get(0).keyword) ? 1 : 0, 1);
        check("round-trip[0].x", rt.get(0).v[1], 111);
        check("round-trip[1].type (swipe)", rt.get(1).v[0], 1);
        check("round-trip[1].keyword empty", (rt.get(1).keyword == null || rt.get(1).keyword.isEmpty()) ? 1 : 0, 1);
        check("versioned blob starts with @2;", blob.startsWith("@2;") ? 1 : 0, 1);
        check("body() strips tag", ProfileCodec.body(blob).startsWith("@") ? 0 : 1, 1);

        System.out.println("== B12: a malformed entry is skipped, never duplicated ==");
        // 8-field entry (truncated) between two valid 9-field entries
        String mixed = "0,1,2,0,0,3,4,5,6;0,1,2,3,4,5,6,7;0,9,9,0,0,3,4,5,6;";
        List<ProfileCodec.Action> m = ProfileCodec.decode(mixed);
        check("malformed skipped -> 2 valid", m.size(), 2);
        check("first kept is entry1 (x=1)", m.get(0).v[1], 1);
        check("second kept is entry3 (x=9)", m.get(1).v[1], 9);
        check("count ignores malformed", ProfileCodec.count(mixed), 2);

        System.out.println();
        if (failures == 0) {
            System.out.println("ALL CHECKS PASSED");
        } else {
            System.out.println(failures + " CHECK(S) FAILED");
            System.exit(1);
        }
    }

    private static void check(String name, int got, int want) {
        boolean ok = got == want;
        if (!ok) {
            failures++;
        }
        System.out.println((ok ? "  PASS " : "  FAIL ") + name + "  (got=" + got + " want=" + want + ")");
    }

    private static String pref(String xml, String name) {
        Pattern p = Pattern.compile("<string name=\"" + Pattern.quote(name) + "\">(.*?)</string>", Pattern.DOTALL);
        Matcher m = p.matcher(xml);
        if (m.find()) {
            return m.group(1);
        }
        throw new IllegalStateException("pref not found: " + name);
    }

    private static String afterSecondHash(String rec) {
        int h1 = rec.indexOf('#');
        int h2 = rec.indexOf('#', h1 + 1);
        return h2 < 0 ? "" : rec.substring(h2 + 1);
    }
}

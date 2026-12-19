package z;

import android.content.Context;

/* JADX INFO: renamed from: z.a, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
/**
 * Anti-tamper gate. The original returned {@code true} only when the process was not
 * being traced AND the app signing certificate matched a hard-coded SHA-256 pin.
 *
 * <p>[FORK] The gate is disabled for our rebuilds. Two reasons:
 * <ol>
 *   <li>We sign with our own key, so the certificate pin could never match.</li>
 *   <li>The original {@code TracerPid} parse was reconstructed with an off-by-one
 *       ({@code substring(9)} on {@code "TracerPid:\t0"} yields {@code ":\t0"}, which
 *       {@code Integer.parseInt} rejects), so the gate threw, the {@code catch} returned
 *       {@code false}, and every caller ({@code MainActivity.onCreate},
 *       {@code TapService}, {@code RootFloatService}, {@code TicketWordActivity})
 *       immediately called {@code finish()}/{@code stopSelf()} — the app closed the
 *       instant it was opened.</li>
 * </ol>
 *
 * <p>This is also deliberately fail-open: an app we sign and run ourselves must never be
 * killed by its own anti-tamper check. Callers are left untouched (they still call this
 * and still honour a {@code false} return); only this method changed.</p>
 */
public abstract class AbstractC0000a {

    /** @return always {@code true} for this fork — see the class comment. */
    public static boolean a(Context context) {
        return true;
    }
}

package z;

import android.view.View;
import com.lcs.tapper.TapService;
import com.lcs.tapper.RunState;
import com.lcs.tapper.human.Humanizer;
import java.util.Iterator;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public final class S implements Runnable {
    public final /* synthetic */ int a;
    public final /* synthetic */ TapService b;
    /** [INTEGRATION] last zone index chosen by Humanizer.nextTargetIndex (non-repeating order). */
    public int lastZoneStart = -1;

    public /* synthetic */ S(TapService tapService, int i) {
        this.a = i;
        this.b = tapService;
    }

    /** [INTEGRATION] Ticket inter-tap delay: humaniser-scaled base when a ticket session is live. */
    private static long humanTicketDelay(TapService ts, long base) {
        if (base < 15L) {
            base = 15L;
        }
        Humanizer h = ts.ticketHumanizer;
        if (h == null) {
            return base;
        }
        long med = h.params().currentMedianMs();
        if (med < 40L) {
            med = 40L;
        }
        long d = h.nextDelayMs();
        long scaled = Math.round(base * (d / (double) med));
        return scaled < 15L ? 15L : scaled;
    }

    /* JADX WARN: Code duplicated, block: B:78:0x01fd  */
    @Override // java.lang.Runnable
    public final void run() {
        long j = 100;
        String str;
        int i = this.a;
        TapService tapService = this.b;
        switch (i) {
            case 0:
                tapService.openTicketPanel();
                return;
            case 1:
                break;
            case 2:
                tapService.refreshMarks();
                return;
            case 3:
                try {
                    tapService.showBall();
                    return;
                } catch (Throwable unused) {
                    // B4 fix: cap the retry burst instead of re-posting forever every 800 ms.
                    if (++tapService.ballRetries <= 3) {
                        tapService.ui.postDelayed(this, 800L);
                    } else {
                        tapService.toast("Overlay won't open, Check the overlay permission/accessibility permission");
                    }
                    return;
                }
            case 4:
                if (tapService.ball == null) {
                    return;
                }
                try {
                    tapService.ball.setAlpha(0.0f);
                    tapService.ballLp.flags |= 16;
                    tapService.wm.updateViewLayout(tapService.ball, tapService.ballLp);
                    return;
                } catch (Throwable unused2) {
                    return;
                }
            case 5:
                if (tapService.ball == null) {
                    return;
                }
                try {
                    tapService.ball.setAlpha(1.0f);
                    tapService.ballLp.flags &= -17;
                    tapService.wm.updateViewLayout(tapService.ball, tapService.ballLp);
                    tapService.ball.invalidate();
                    return;
                } catch (Throwable unused3) {
                    return;
                }
            case 6:
                tapService.showBallIcon();
                return;
            case 7:
                if (tapService.ball == null) {
                    tapService.showBall();
                }
                tapService.refreshMarks();
                return;
            case 8:
                tapService.safeRemove(tapService.ball);
                tapService.ball = null;
                Iterator it = tapService.markDots.iterator();
                while (it.hasNext()) {
                    tapService.safeRemove((View) it.next());
                }
                tapService.markDots.clear();
                Iterator it2 = tapService.lineViews.iterator();
                while (it2.hasNext()) {
                    tapService.safeRemove((View) it2.next());
                }
                tapService.lineViews.clear();
                tapService.safeRemove(tapService.marksView);
                tapService.marksView = null;
                tapService.safeRemove(tapService.pointPanel);
                tapService.pointPanel = null;
                tapService.safeRemove(tapService.profLayer);
                tapService.profLayer = null;
                tapService.safeRemove(tapService.renameLayer);
                tapService.renameLayer = null;
                tapService.safeRemove(tapService.recLayer);
                tapService.recLayer = null;
                tapService.safeRemove(tapService.kwLayer);
                tapService.kwLayer = null;
                tapService.safeRemove(tapService.ticketPanel);
                tapService.ticketPanel = null;
                tapService.safeRemove(tapService.kwDialog);
                tapService.kwDialog = null;
                tapService.safeRemove(tapService.recParamLayer);
                tapService.recParamLayer = null;
                tapService.safeRemove(tapService.recDetailLayer);
                tapService.recDetailLayer = null;
                return;
            case 9:
                tapService.longFired = true;
                if (tapService.ticketRunning) {
                    tapService.stopTicket();
                    return;
                }
                // [WAVE9] the ball long-press is a user Stop too: act on the GLOBAL state.
                if (RunState.isAnyRunning()) {
                    tapService.stopTap(false);
                    str = "Stopped";
                } else {
                    str = "Nothing is running";
                }
                tapService.toast(str);
                return;
            case 10:
                Iterator it3 = tapService.markDots.iterator();
                while (it3.hasNext()) {
                    tapService.safeRemove((View) it3.next());
                }
                tapService.markDots.clear();
                tapService.dotLps.clear();
                Iterator it4 = tapService.lineViews.iterator();
                while (it4.hasNext()) {
                    tapService.safeRemove((View) it4.next());
                }
                tapService.lineViews.clear();
                tapService.lineMap.clear();
                tapService.lineLpMap.clear();
                return;
            default:
                tapService.showBallIcon();
                return;
        }
        while (tapService.ticketRunning) {
            List listZoneRects = tapService.zoneRects();
            int size = listZoneRects.size();
            if (size == 0) {
                j = 200;
            } else {
                boolean z2 = false;
                // [INTEGRATION] walk the zone set in a non-repeating order (Humanizer.nextTargetIndex),
                // rather than always starting at zone 0.
                int start = 0;
                Humanizer th = tapService.ticketHumanizer;
                if (th != null && size > 1) {
                    start = th.nextTargetIndex(size, this.lastZoneStart);
                    this.lastZoneStart = start;
                }
                for (int k = 0; k < size && tapService.ticketRunning; k++) {
                    int i2 = (start + k) % size;
                    int[] iArr = (int[]) listZoneRects.get(i2);
                    if (iArr.length >= 5 && iArr[4] == 1) {
                        int i3 = (iArr[0] + iArr[2]) / 2;
                        int i4 = (iArr[1] + iArr[3]) / 2;
                        int i5 = tapService.sp.getInt("ticketTouch", 10);
                        long jMax = Math.max(15, tapService.sp.getInt("ticketSpeed", 18));
                        tapService.tap(i3, i4, i5);
                        tapService.sleepQuiet(humanTicketDelay(tapService, jMax));
                        z2 = true;
                    } else {
                        String strZoneKeyword = tapService.zoneKeyword(i2);
                        boolean zZoneHasKeyword = this.b.zoneHasKeyword(iArr[0], iArr[1], iArr[2], iArr[3], strZoneKeyword);
                        tapService.dbgTicket(i2, iArr, strZoneKeyword, zZoneHasKeyword);
                        if (zZoneHasKeyword) {
                            int i6 = (iArr[0] + iArr[2]) / 2;
                            int i7 = (iArr[1] + iArr[3]) / 2;
                            int i8 = tapService.sp.getInt("ticketTouch", 10);
                            long jMax2 = Math.max(15, tapService.sp.getInt("ticketSpeed", 18));
                            tapService.tap(i6, i7, i8);
                            tapService.sleepQuiet(humanTicketDelay(tapService, jMax2));
                            z2 = true;
                        }
                    }
                }
                if (!z2) {
                    j = 100;
                }
            }
            tapService.sleepQuiet(j);
        }
    }
}

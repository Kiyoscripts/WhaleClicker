package z;

import android.view.View;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.RunState;
import java.util.Iterator;

/* JADX INFO: renamed from: z.q, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class RunnableC0016q implements Runnable {
    public final /* synthetic */ int a;
    public final /* synthetic */ RootFloatService b;

    public /* synthetic */ RunnableC0016q(RootFloatService rootFloatService, int i) {
        this.a = i;
        this.b = rootFloatService;
    }

    @Override // java.lang.Runnable
    public final void run() {
        String str;
        int i = this.a;
        RootFloatService rootFloatService = this.b;
        switch (i) {
            case 0:
                Iterator it = rootFloatService.markDots.iterator();
                while (it.hasNext()) {
                    rootFloatService.safeRemove((View) it.next());
                }
                rootFloatService.markDots.clear();
                rootFloatService.dotLps.clear();
                Iterator it2 = rootFloatService.lineViews.iterator();
                while (it2.hasNext()) {
                    rootFloatService.safeRemove((View) it2.next());
                }
                rootFloatService.lineViews.clear();
                rootFloatService.lineMap.clear();
                rootFloatService.lineLpMap.clear();
                break;
            case 1:
                // [WAVE4] rootUsable() probe removed — Shizuku-only, no root. (Was: stopSelf if no root.)
                break;
            case 2:
                if (rootFloatService.ball != null) {
                    try {
                        rootFloatService.ball.setAlpha(0.0f);
                        rootFloatService.ballLp.flags |= 16;
                        rootFloatService.wm.updateViewLayout(rootFloatService.ball, rootFloatService.ballLp);
                    } catch (Throwable unused) {
                        return;
                    }
                    break;
                }
                break;
            case 3:
                // [WAVE4] checkRoot() probe removed — Shizuku-only, no root.
                break;
            case 4:
                if (rootFloatService.ball != null) {
                    try {
                        rootFloatService.ball.setAlpha(1.0f);
                        rootFloatService.ballLp.flags &= -17;
                        rootFloatService.wm.updateViewLayout(rootFloatService.ball, rootFloatService.ballLp);
                        rootFloatService.ball.invalidate();
                    } catch (Throwable unused2) {
                        return;
                    }
                    break;
                }
                break;
            case 5:
                rootFloatService.showBallIcon();
                break;
            case 6:
                try {
                    rootFloatService.showBall();
                } catch (Throwable unused3) {
                    // B4 fix: cap the retry burst instead of re-posting forever every 800 ms.
                    if (++rootFloatService.ballRetries <= 3) {
                        rootFloatService.ui.postDelayed(this, 800L);
                    } else {
                        rootFloatService.toast("Overlay won't open, Check the overlay permission/accessibility permission");
                    }
                    return;
                }
                break;
            case 7:
                rootFloatService.safeRemove(rootFloatService.ball);
                rootFloatService.ball = null;
                Iterator it3 = rootFloatService.markDots.iterator();
                while (it3.hasNext()) {
                    rootFloatService.safeRemove((View) it3.next());
                }
                rootFloatService.markDots.clear();
                Iterator it4 = rootFloatService.lineViews.iterator();
                while (it4.hasNext()) {
                    rootFloatService.safeRemove((View) it4.next());
                }
                rootFloatService.lineViews.clear();
                rootFloatService.safeRemove(rootFloatService.marksView);
                rootFloatService.marksView = null;
                rootFloatService.safeRemove(rootFloatService.pointPanel);
                rootFloatService.pointPanel = null;
                rootFloatService.safeRemove(rootFloatService.profLayer);
                rootFloatService.profLayer = null;
                rootFloatService.safeRemove(rootFloatService.renameLayer);
                rootFloatService.renameLayer = null;
                rootFloatService.safeRemove(rootFloatService.recLayer);
                rootFloatService.recLayer = null;
                rootFloatService.safeRemove(rootFloatService.recParamLayer);
                rootFloatService.recParamLayer = null;
                rootFloatService.safeRemove(rootFloatService.recDetailLayer);
                rootFloatService.recDetailLayer = null;
                break;
            case 8:
                rootFloatService.longFired = true;
                // [WAVE9] the ball long-press is a user Stop too: act on the GLOBAL state and stop
                // whichever host is running, not just this one.
                if (RunState.isAnyRunning()) {
                    rootFloatService.stopTap(false);
                    str = "Stopped";
                } else {
                    str = "Nothing is running";
                }
                rootFloatService.toast(str);
                break;
            case 9:
            case 10:
                // [WAVE4] persistent `su` shell removed (suProc/drain gone); nothing to drain.
                break;
            default:
                rootFloatService.refreshMarks();
                break;
        }
    }
}

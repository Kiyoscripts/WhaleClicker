package z;

import android.app.Service;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import com.lcs.tapper.OverlayBounds;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.SidebarUi;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class A implements View.OnTouchListener {
    public final /* synthetic */ int a;
    public float b;
    public float c;
    public int d;
    public int e;
    public boolean f;
    public final /* synthetic */ int g;
    public final /* synthetic */ Service h;

    public /* synthetic */ A(Service service, int i, int i2) {
        this.a = i2;
        this.h = service;
        this.g = i;
    }

    @Override // android.view.View.OnTouchListener
    public final boolean onTouch(View view, MotionEvent motionEvent) {
        int i = this.a;
        int i2 = this.g;
        Service service = this.h;
        switch (i) {
            case 0:
                int actionMasked = motionEvent.getActionMasked();
                if (actionMasked == 0) {
                    this.b = motionEvent.getRawX();
                    this.c = motionEvent.getRawY();
                    RootFloatService rootFloatService = (RootFloatService) service;
                    this.d = rootFloatService.ballLp.x;
                    this.e = rootFloatService.ballLp.y;
                    this.f = false;
                    rootFloatService.longFired = false;
                    SidebarUi.brighten(rootFloatService.ball);
                    rootFloatService.ui.postDelayed(rootFloatService.longPressRunnable, 600L);
                    return true;
                }
                if (actionMasked != 1) {
                    if (actionMasked == 2) {
                        float rawX = motionEvent.getRawX() - this.b;
                        float rawY = motionEvent.getRawY() - this.c;
                        float f = i2;
                        if ((Math.abs(rawX) > f || Math.abs(rawY) > f) && !this.f) {
                            this.f = true;
                            RootFloatService rootFloatService2 = (RootFloatService) service;
                            rootFloatService2.ui.removeCallbacks(rootFloatService2.longPressRunnable);
                        }
                        RootFloatService rootFloatService3 = (RootFloatService) service;
                        // [V2] keep the dragged sidebar handle inside usable bounds in either orientation.
                        OverlayBounds b3 = rootFloatService3.boundsOrDefault();
                        int bw3 = SidebarUi.dp(rootFloatService3, SidebarUi.HIT_W_DP);
                        int bh3 = SidebarUi.dp(rootFloatService3, SidebarUi.HIT_H_DP);
                        rootFloatService3.ballLp.x = OverlayBounds.clamp(this.d + ((int) rawX), b3.left,
                                Math.max(b3.left, b3.right - bw3));
                        rootFloatService3.ballLp.y = OverlayBounds.clamp(this.e + ((int) rawY), b3.top,
                                Math.max(b3.top, b3.bottom - bh3));
                        try {
                            ((RootFloatService) service).wm.updateViewLayout(((RootFloatService) service).ball, ((RootFloatService) service).ballLp);
                            return true;
                        } catch (Throwable unused) {
                            return true;
                        }
                    }
                    if (actionMasked != 3) {
                        return false;
                    }
                }
                RootFloatService rootFloatService4 = (RootFloatService) service;
                rootFloatService4.ui.removeCallbacks(rootFloatService4.longPressRunnable);
                if (rootFloatService4.longFired) {
                    rootFloatService4.longFired = false;
                    try { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); } catch (Throwable ignored) {}
                    return true;
                }
                if (this.f) {
                    // [V5] Horizontal inward swipe (>= 32dp) opens the sidebar rail immediately.
                    float dxSwipe = motionEvent.getRawX() - this.b;
                    float dySwipe = motionEvent.getRawY() - this.c;
                    int swipeThresh = SidebarUi.dp(rootFloatService4, 32.0f);
                    boolean wasRight = rootFloatService4.sp.getBoolean(SidebarUi.PREF_DOCK_RIGHT, true);
                    boolean inward = wasRight ? (dxSwipe <= -swipeThresh) : (dxSwipe >= swipeThresh);
                    if (inward && Math.abs(dxSwipe) > Math.abs(dySwipe) * 1.4f) {
                        SidebarUi.brighten(rootFloatService4.ball);
                        rootFloatService4.openPanel();
                        return true;
                    }
                    // [V2] snap the sidebar handle flush to the nearest left/right edge; persist normalized Y ratio.
                    OverlayBounds b5 = rootFloatService4.boundsOrDefault();
                    int bw5 = SidebarUi.dp(rootFloatService4, SidebarUi.HIT_W_DP);
                    int bh5 = SidebarUi.dp(rootFloatService4, SidebarUi.HIT_H_DP);
                    boolean dockRight = (rootFloatService4.ballLp.x + (bw5 / 2)) > ((b5.left + b5.right) / 2);
                    rootFloatService4.ballLp.x = dockRight ? Math.max(b5.left, b5.right - bw5) : b5.left;
                    SidebarUi.updateSide(rootFloatService4, rootFloatService4.ball, dockRight);
                    SidebarUi.applyGestureExclusion(rootFloatService4.ball, bw5, bh5);
                    try {
                        rootFloatService4.wm.updateViewLayout(rootFloatService4.ball, rootFloatService4.ballLp);
                    } catch (Throwable ignored) {
                    }
                    SidebarUi.savePosition(rootFloatService4.sp, b5, bh5, dockRight, rootFloatService4.ballLp.y);
                    SidebarUi.scheduleAutoDim(rootFloatService4.ui, rootFloatService4.ball, 4000L);
                    return true;
                }
                rootFloatService4.togglePanel();
                return true;
            default:
                int actionMasked2 = motionEvent.getActionMasked();
                if (actionMasked2 == 0) {
                    this.b = motionEvent.getRawX();
                    this.c = motionEvent.getRawY();
                    TapService tapService = (TapService) service;
                    this.d = tapService.ballLp.x;
                    this.e = tapService.ballLp.y;
                    this.f = false;
                    tapService.longFired = false;
                    SidebarUi.brighten(tapService.ball);
                    tapService.ui.postDelayed(tapService.longPressRunnable, 600L);
                    return true;
                }
                if (actionMasked2 != 1) {
                    if (actionMasked2 == 2) {
                        float rawX2 = motionEvent.getRawX() - this.b;
                        float rawY2 = motionEvent.getRawY() - this.c;
                        float f2 = i2;
                        if ((Math.abs(rawX2) > f2 || Math.abs(rawY2) > f2) && !this.f) {
                            this.f = true;
                            TapService tapService2 = (TapService) service;
                            tapService2.ui.removeCallbacks(tapService2.longPressRunnable);
                        }
                        TapService tapService3 = (TapService) service;
                        // [V2] keep the dragged sidebar handle inside usable bounds in either orientation.
                        OverlayBounds b4 = tapService3.boundsOrDefault();
                        int bw4 = SidebarUi.dp(tapService3, SidebarUi.HIT_W_DP);
                        int bh4 = SidebarUi.dp(tapService3, SidebarUi.HIT_H_DP);
                        tapService3.ballLp.x = OverlayBounds.clamp(this.d + ((int) rawX2), b4.left,
                                Math.max(b4.left, b4.right - bw4));
                        tapService3.ballLp.y = OverlayBounds.clamp(this.e + ((int) rawY2), b4.top,
                                Math.max(b4.top, b4.bottom - bh4));
                        try {
                            ((TapService) service).wm.updateViewLayout(((TapService) service).ball, ((TapService) service).ballLp);
                            return true;
                        } catch (Throwable unused2) {
                            return true;
                        }
                    }
                    if (actionMasked2 != 3) {
                        return false;
                    }
                }
                TapService tapService4 = (TapService) service;
                tapService4.ui.removeCallbacks(tapService4.longPressRunnable);
                if (tapService4.longFired) {
                    tapService4.longFired = false;
                    try { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); } catch (Throwable ignored) {}
                    return true;
                }
                if (this.f) {
                    // [V5] Horizontal inward swipe (>= 32dp) opens the sidebar rail immediately.
                    float dxSwipe2 = motionEvent.getRawX() - this.b;
                    float dySwipe2 = motionEvent.getRawY() - this.c;
                    int swipeThresh2 = SidebarUi.dp(tapService4, 32.0f);
                    boolean wasRight2 = tapService4.sp.getBoolean(SidebarUi.PREF_DOCK_RIGHT, true);
                    boolean inward2 = wasRight2 ? (dxSwipe2 <= -swipeThresh2) : (dxSwipe2 >= swipeThresh2);
                    if (inward2 && Math.abs(dxSwipe2) > Math.abs(dySwipe2) * 1.4f) {
                        SidebarUi.brighten(tapService4.ball);
                        tapService4.openPanel();
                        return true;
                    }
                    // [V2] snap the sidebar handle flush to the nearest left/right edge; persist normalized Y ratio.
                    OverlayBounds b5 = tapService4.boundsOrDefault();
                    int bw5 = SidebarUi.dp(tapService4, SidebarUi.HIT_W_DP);
                    int bh5 = SidebarUi.dp(tapService4, SidebarUi.HIT_H_DP);
                    boolean dockRight = (tapService4.ballLp.x + (bw5 / 2)) > ((b5.left + b5.right) / 2);
                    tapService4.ballLp.x = dockRight ? Math.max(b5.left, b5.right - bw5) : b5.left;
                    SidebarUi.updateSide(tapService4, tapService4.ball, dockRight);
                    SidebarUi.applyGestureExclusion(tapService4.ball, bw5, bh5);
                    try {
                        tapService4.wm.updateViewLayout(tapService4.ball, tapService4.ballLp);
                    } catch (Throwable ignored) {
                    }
                    SidebarUi.savePosition(tapService4.sp, b5, bh5, dockRight, tapService4.ballLp.y);
                    SidebarUi.scheduleAutoDim(tapService4.ui, tapService4.ball, 4000L);
                    return true;
                }
                tapService4.togglePanel();
                return true;
        }
    }
}

package z;

import android.app.Service;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import com.lcs.tapper.OverlayBounds;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class G implements View.OnTouchListener {
    public final /* synthetic */ int a;
    public float b;
    public float c;
    public int d;
    public int e;
    public boolean f;
    public final /* synthetic */ WindowManager.LayoutParams g;
    public final /* synthetic */ int h;
    public final /* synthetic */ int i;
    public final /* synthetic */ int j;
    public final /* synthetic */ int k;
    public final /* synthetic */ Service l;

    public /* synthetic */ G(Service service, WindowManager.LayoutParams layoutParams, int i, int i2, int i3, int i4, int i5) {
        this.a = i5;
        this.l = service;
        this.g = layoutParams;
        this.h = i;
        this.i = i2;
        this.j = i3;
        this.k = i4;
    }

    @Override // android.view.View.OnTouchListener
    public final boolean onTouch(View view, MotionEvent motionEvent) {
        int i;
        int i2;
        int i3;
        int i4;
        int i5;
        int i6;
        int i7;
        int i8;
        int i9 = this.a;
        int i10 = this.h;
        int i11 = this.i;
        int i12 = this.k;
        int i13 = this.j;
        Service service = this.l;
        WindowManager.LayoutParams layoutParams = this.g;
        switch (i9) {
            case 0:
                int actionMasked = motionEvent.getActionMasked();
                if (actionMasked != 0) {
                    if (actionMasked == 1) {
                        RootFloatService rootFloatService = (RootFloatService) service;
                        rootFloatService.hideCrosshairHud();
                        if (rootFloatService.running) {
                            return true;
                        }
                        if (!this.f) {
                            rootFloatService.openEdit(i11);
                            return true;
                        }
                        int i14 = i13 / 2;
                        rootFloatService.moveAct(i11, i12, layoutParams.x + i14, i14 + layoutParams.y);
                        return true;
                    }
                    if (actionMasked == 3) {
                        ((RootFloatService) service).hideCrosshairHud();
                        layoutParams.x = this.d;
                        layoutParams.y = this.e;
                        this.f = false;
                        try {
                            ((RootFloatService) service).wm.updateViewLayout(view, layoutParams);
                        } catch (Throwable ignored) {
                        }
                        return true;
                    }
                    if (actionMasked == 2) {
                        RootFloatService rootFloatService2 = (RootFloatService) service;
                        if (!rootFloatService2.running) {
                            float rawX = motionEvent.getRawX() - this.b;
                            float rawY = motionEvent.getRawY() - this.c;
                            float f = i10;
                            if (Math.abs(rawX) > f || Math.abs(rawY) > f) {
                                this.f = true;
                            }
                            OverlayBounds ob = OverlayBounds.current(service);
                            int rawNewX = this.d + ((int) rawX);
                            int rawNewY = this.e + ((int) rawY);
                            layoutParams.x = OverlayBounds.clamp(rawNewX, ob.left, Math.max(ob.left, ob.right - i13));
                            layoutParams.y = OverlayBounds.clamp(rawNewY, ob.top, Math.max(ob.top, ob.bottom - i13));
                            try {
                                ((RootFloatService) service).wm.updateViewLayout(view, layoutParams);
                            } catch (Throwable unused) {
                            }
                            rootFloatService2.showCrosshairHud(layoutParams.x + (i13 / 2), layoutParams.y + (i13 / 2));
                            H act = RootFloatService.getAct(i11);
                            if (act == null || act.a != 1) {
                                return true;
                            }
                            int i15 = i13 / 2;
                            int i16 = layoutParams.x + i15;
                            int i17 = layoutParams.y + i15;
                            int i18 = this.i;
                            if (i12 == 1) {
                                int i19 = act.b;
                                i7 = act.c;
                                i8 = i16;
                                i5 = i17;
                                i6 = i19;
                            } else {
                                int i20 = act.d;
                                i5 = act.e;
                                i6 = i16;
                                i7 = i17;
                                i8 = i20;
                            }
                            rootFloatService2.liveLine(i18, i6, i7, i8, i5);
                            return true;
                        }
                    }
                } else if (!((RootFloatService) service).running) {
                    this.b = motionEvent.getRawX();
                    this.c = motionEvent.getRawY();
                    this.d = layoutParams.x;
                    this.e = layoutParams.y;
                    this.f = false;
                    return true;
                }
                return false;
            default:
                int actionMasked2 = motionEvent.getActionMasked();
                if (actionMasked2 != 0) {
                    if (actionMasked2 == 1) {
                        TapService tapService = (TapService) service;
                        tapService.hideCrosshairHud();
                        if (tapService.running) {
                            return true;
                        }
                        if (!this.f) {
                            tapService.openEdit(i11);
                            return true;
                        }
                        int i21 = i13 / 2;
                        tapService.moveAct(i11, i12, layoutParams.x + i21, i21 + layoutParams.y);
                        return true;
                    }
                    if (actionMasked2 == 3) {
                        ((TapService) service).hideCrosshairHud();
                        layoutParams.x = this.d;
                        layoutParams.y = this.e;
                        this.f = false;
                        try {
                            ((TapService) service).wm.updateViewLayout(view, layoutParams);
                        } catch (Throwable ignored) {
                        }
                        return true;
                    }
                    if (actionMasked2 == 2) {
                        TapService tapService2 = (TapService) service;
                        if (!tapService2.running) {
                            float rawX2 = motionEvent.getRawX() - this.b;
                            float rawY2 = motionEvent.getRawY() - this.c;
                            float f2 = i10;
                            if (Math.abs(rawX2) > f2 || Math.abs(rawY2) > f2) {
                                this.f = true;
                            }
                            OverlayBounds ob2 = OverlayBounds.current(service);
                            int rawNewX2 = this.d + ((int) rawX2);
                            int rawNewY2 = this.e + ((int) rawY2);
                            layoutParams.x = OverlayBounds.clamp(rawNewX2, ob2.left, Math.max(ob2.left, ob2.right - i13));
                            layoutParams.y = OverlayBounds.clamp(rawNewY2, ob2.top, Math.max(ob2.top, ob2.bottom - i13));
                            try {
                                ((TapService) service).wm.updateViewLayout(view, layoutParams);
                            } catch (Throwable unused2) {
                            }
                            tapService2.showCrosshairHud(layoutParams.x + (i13 / 2), layoutParams.y + (i13 / 2));
                            a0 act2 = TapService.getAct(i11);
                            if (act2 == null || act2.a != 1) {
                                return true;
                            }
                            int i22 = i13 / 2;
                            int i23 = layoutParams.x + i22;
                            int i24 = layoutParams.y + i22;
                            int i25 = this.i;
                            if (i12 == 1) {
                                int i26 = act2.b;
                                i3 = act2.c;
                                i4 = i23;
                                i = i24;
                                i2 = i26;
                            } else {
                                int i27 = act2.d;
                                i = act2.e;
                                i2 = i23;
                                i3 = i24;
                                i4 = i27;
                            }
                            tapService2.liveLine(i25, i2, i3, i4, i);
                            return true;
                        }
                    }
                } else if (!((TapService) service).running) {
                    this.b = motionEvent.getRawX();
                    this.c = motionEvent.getRawY();
                    this.d = layoutParams.x;
                    this.e = layoutParams.y;
                    this.f = false;
                    return true;
                }
                return false;
        }
    }
}

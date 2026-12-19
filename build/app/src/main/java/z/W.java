package z;

import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class W implements View.OnTouchListener {
    public float a;
    public float b;
    public int c;
    public int d;
    public boolean e;
    public final /* synthetic */ WindowManager.LayoutParams f;
    public final /* synthetic */ int g;
    public final /* synthetic */ TapService h;

    public W(TapService tapService, WindowManager.LayoutParams layoutParams, int i) {
        this.h = tapService;
        this.f = layoutParams;
        this.g = i;
    }

    @Override // android.view.View.OnTouchListener
    public final boolean onTouch(View view, MotionEvent motionEvent) {
        int actionMasked = motionEvent.getActionMasked();
        WindowManager.LayoutParams layoutParams = this.f;
        if (actionMasked == 0) {
            this.a = motionEvent.getRawX();
            this.b = motionEvent.getRawY();
            this.c = layoutParams.x;
            this.d = layoutParams.y;
            this.e = false;
            return true;
        }
        TapService tapService = this.h;
        if (actionMasked == 1) {
            if (this.e) {
                tapService.sp.edit().putInt("panelX", layoutParams.x).putInt("panelY", layoutParams.y).apply();
            }
            return this.e;
        }
        if (actionMasked != 2) {
            return false;
        }
        float rawX = motionEvent.getRawX() - this.a;
        float rawY = motionEvent.getRawY() - this.b;
        if (Math.abs(rawX) > tapService.dp(4.0f) || Math.abs(rawY) > tapService.dp(4.0f)) {
            this.e = true;
        }
        if (this.e) {
            // [WAVE6] clamp the drag inside the *usable* bounds (bars/cutout removed), not the raw metrics.
            com.lcs.tapper.OverlayBounds b = tapService.boundsOrDefault();
            int panelW = layoutParams.width > 0 ? layoutParams.width : this.g;
            int panelH = layoutParams.height > 0 ? layoutParams.height : tapService.dp(80.0f);
            layoutParams.x = com.lcs.tapper.OverlayBounds.clamp(this.c + ((int) rawX), b.left,
                    Math.max(b.left, b.right - panelW));
            layoutParams.y = com.lcs.tapper.OverlayBounds.clamp(this.d + ((int) rawY), b.top,
                    Math.max(b.top, b.bottom - panelH));
            try {
                tapService.wm.updateViewLayout(tapService.panel, layoutParams);
            } catch (Throwable unused) {
            }
        }
        return true;
    }
}

package z;

import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class P implements View.OnTouchListener {
    public float a;
    public float b;
    public final int[] c = new int[2];
    public final /* synthetic */ d0 d;
    public final /* synthetic */ FrameLayout e;
    public final /* synthetic */ TapService f;

    public P(TapService tapService, d0 d0Var, FrameLayout frameLayout) {
        this.f = tapService;
        this.d = d0Var;
        this.e = frameLayout;
    }

    @Override // android.view.View.OnTouchListener
    public final boolean onTouch(View view, MotionEvent motionEvent) {
        int[] iArr = this.c;
        view.getLocationOnScreen(iArr);
        float x = motionEvent.getX();
        float y = motionEvent.getY();
        int actionMasked = motionEvent.getActionMasked();
        d0 d0Var = this.d;
        if (actionMasked == 0) {
            this.a = x;
            this.b = y;
            int i = (int) x;
            int i2 = (int) y;
            d0Var.a.set(i, i2, i, i2);
            d0Var.invalidate();
            return true;
        }
        if (actionMasked != 1) {
            if (actionMasked != 2) {
                return true;
            }
            d0Var.a.set((int) Math.min(this.a, x), (int) Math.min(this.b, y), (int) Math.max(this.a, x), (int) Math.max(this.b, y));
            d0Var.invalidate();
            return true;
        }
        int iMin = iArr[0] + ((int) Math.min(this.a, x));
        int iMin2 = iArr[1] + ((int) Math.min(this.b, y));
        int iMax = iArr[0] + ((int) Math.max(this.a, x));
        int iMax2 = iArr[1] + ((int) Math.max(this.b, y));
        int i3 = iMax - iMin;
        TapService tapService = this.f;
        if (i3 < tapService.dp(40.0f) || iMax2 - iMin2 < tapService.dp(24.0f)) {
            tapService.toast("Box too small — draw it again");
            return true;
        }
        String string = tapService.sp.getString("ticket_zones", "");
        if (string.length() > 0 && !string.endsWith(";")) {
            string = string.concat(";");
        }
        tapService.sp.edit().putString("ticket_zones", string + iMin + "," + iMin2 + "," + iMax + "," + iMax2 + ",;").apply();
        tapService.ticketPickLayer = null; // [WAVE9] the field tracks the layer; clear it on success
        tapService.safeRemove(this.e);
        tapService.toast("Area added — tap it to set the keyword");
        tapService.ui.postDelayed(new RunnableC0005f(this, 6), 260L);
        return true;
    }
}

package z;

import android.app.Service;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class B implements ViewTreeObserver.OnGlobalLayoutListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ FrameLayout b;
    public final /* synthetic */ View c;
    public final /* synthetic */ Service d;

    public /* synthetic */ B(Service service, FrameLayout frameLayout, LinearLayout linearLayout, int i) {
        this.a = i;
        this.d = service;
        this.b = frameLayout;
        this.c = linearLayout;
    }

    @Override // android.view.ViewTreeObserver.OnGlobalLayoutListener
    public final void onGlobalLayout() {
        int i = this.a;
        View view = this.c;
        FrameLayout frameLayout = this.b;
        Service service = this.d;
        switch (i) {
            case 0:
                try {
                    Rect rect = new Rect();
                    frameLayout.getWindowVisibleDisplayFrame(rect);
                    int iMax = Math.max(0, ((RootFloatService) service).getResources().getDisplayMetrics().heightPixels - rect.bottom);
                    view.animate().translationY(iMax > ((RootFloatService) service).dp(80.0f) ? (-Math.min(iMax, ((RootFloatService) service).dp(360.0f))) / 2.0f : 0.0f).setDuration(180L).start();
                } catch (Throwable unused) {
                    return;
                }
                break;
            default:
                try {
                    Rect rect2 = new Rect();
                    frameLayout.getWindowVisibleDisplayFrame(rect2);
                    int iMax2 = Math.max(0, ((TapService) service).getResources().getDisplayMetrics().heightPixels - rect2.bottom);
                    view.animate().translationY(iMax2 > ((TapService) service).dp(80.0f) ? (-Math.min(iMax2, ((TapService) service).dp(360.0f))) / 2.0f : 0.0f).setDuration(180L).start();
                } catch (Throwable unused2) {
                    return;
                }
                break;
        }
    }
}

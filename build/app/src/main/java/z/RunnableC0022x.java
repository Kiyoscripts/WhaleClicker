package z;

import android.os.SystemClock;
import android.view.View;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.TapService;

/* JADX INFO: renamed from: z.x, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class RunnableC0022x implements Runnable {
    public final /* synthetic */ int a;
    public final /* synthetic */ long b;
    public final /* synthetic */ Runnable c;

    public /* synthetic */ RunnableC0022x(Runnable runnable, long j, int i) {
        this.a = i;
        this.c = runnable;
        this.b = j;
    }

    @Override // java.lang.Runnable
    public final void run() {
        float f;
        float f2;
        int i = this.a;
        Runnable runnable = this.c;
        long j = this.b;
        switch (i) {
            case 0:
                float fMin = Math.min(1.0f, (SystemClock.uptimeMillis() - j) / 460.0f);
                float fCos = (float) (1.0d - (Math.cos(11.0f * fMin) * Math.exp(fMin * (-6.0f))));
                float fCos2 = (float) (1.0d - (Math.cos(13.0f * fMin) * Math.exp((-5.0f) * fMin)));
                if (fCos > 1.16f) {
                    fCos = 1.16f;
                }
                f = fCos2 <= 1.16f ? fCos2 : 1.16f;
                if (fCos < 0.0f) {
                    fCos = 0.0f;
                }
                f2 = f >= 0.0f ? f : 0.0f;
                RunnableC0023y runnableC0023y = (RunnableC0023y) runnable;
                runnableC0023y.d.setScaleX((fCos * 0.4f) + 0.6f);
                View view = runnableC0023y.d;
                view.setScaleY((f2 * 0.5f) + 0.5f);
                view.setAlpha(Math.min(1.0f, 3.4f * fMin));
                if (fMin >= 1.0f) {
                    view.setScaleX(1.0f);
                    view.setScaleY(1.0f);
                    view.setAlpha(1.0f);
                } else {
                    ((RootFloatService) runnableC0023y.e).ui.postDelayed(this, 16L);
                }
                break;
            default:
                float fMin2 = Math.min(1.0f, (SystemClock.uptimeMillis() - j) / 460.0f);
                float fCos3 = (float) (1.0d - (Math.cos(11.0f * fMin2) * Math.exp(fMin2 * (-6.0f))));
                float fCos4 = (float) (1.0d - (Math.cos(13.0f * fMin2) * Math.exp((-5.0f) * fMin2)));
                if (fCos3 > 1.16f) {
                    fCos3 = 1.16f;
                }
                f = fCos4 <= 1.16f ? fCos4 : 1.16f;
                if (fCos3 < 0.0f) {
                    fCos3 = 0.0f;
                }
                f2 = f >= 0.0f ? f : 0.0f;
                RunnableC0023y runnableC0023y2 = (RunnableC0023y) runnable;
                runnableC0023y2.d.setScaleX((fCos3 * 0.4f) + 0.6f);
                View view2 = runnableC0023y2.d;
                view2.setScaleY((f2 * 0.5f) + 0.5f);
                view2.setAlpha(Math.min(1.0f, 3.4f * fMin2));
                if (fMin2 >= 1.0f) {
                    view2.setScaleX(1.0f);
                    view2.setScaleY(1.0f);
                    view2.setAlpha(1.0f);
                } else {
                    ((TapService) runnableC0023y2.e).ui.postDelayed(this, 16L);
                }
                break;
        }
    }
}

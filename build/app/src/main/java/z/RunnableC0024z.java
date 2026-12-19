package z;

import android.os.SystemClock;
import android.view.View;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.TapService;

/* JADX INFO: renamed from: z.z, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class RunnableC0024z implements Runnable {
    public final /* synthetic */ int a;
    public final /* synthetic */ long b;
    public final /* synthetic */ float c;
    public final /* synthetic */ float d;
    public final /* synthetic */ Runnable e;

    public /* synthetic */ RunnableC0024z(Runnable runnable, long j, float f, float f2, int i) {
        this.a = i;
        this.e = runnable;
        this.b = j;
        this.c = f;
        this.d = f2;
    }

    @Override // java.lang.Runnable
    public final void run() {
        int i = this.a;
        float f = this.d;
        Runnable runnable = this.e;
        float f2 = this.c;
        long j = this.b;
        switch (i) {
            case 0:
                float fMin = Math.min(1.0f, (SystemClock.uptimeMillis() - j) / 160.0f);
                float f3 = f2 - (0.22f * fMin);
                RunnableC0012m runnableC0012m = (RunnableC0012m) runnable;
                ((View) runnableC0012m.b).setScaleX(Math.max(0.02f, f3));
                Object obj = runnableC0012m.b;
                ((View) obj).setScaleY(Math.max(0.02f, f3));
                ((View) obj).setAlpha((1.0f - fMin) * f);
                RootFloatService rootFloatService = (RootFloatService) runnableC0012m.c;
                if (fMin >= 1.0f) {
                    rootFloatService.safeRemove((View) obj);
                } else {
                    rootFloatService.ui.postDelayed(this, 16L);
                }
                break;
            default:
                float fMin2 = Math.min(1.0f, (SystemClock.uptimeMillis() - j) / 160.0f);
                float f4 = f2 - (0.22f * fMin2);
                RunnableC0012m runnableC0012m2 = (RunnableC0012m) runnable;
                ((View) runnableC0012m2.b).setScaleX(Math.max(0.02f, f4));
                Object obj2 = runnableC0012m2.b;
                ((View) obj2).setScaleY(Math.max(0.02f, f4));
                ((View) obj2).setAlpha((1.0f - fMin2) * f);
                TapService tapService = (TapService) runnableC0012m2.c;
                if (fMin2 >= 1.0f) {
                    tapService.safeRemove((View) obj2);
                } else {
                    tapService.ui.postDelayed(this, 16L);
                }
                break;
        }
    }
}

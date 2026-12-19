package z;

import android.app.Service;
import android.os.SystemClock;
import android.view.View;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.TapService;

/* JADX INFO: renamed from: z.y, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class RunnableC0023y implements Runnable {
    public final /* synthetic */ int a;
    public final /* synthetic */ float b;
    public final /* synthetic */ float c;
    public final /* synthetic */ View d;
    public final /* synthetic */ Service e;

    public /* synthetic */ RunnableC0023y(Service service, float f, float f2, View view, int i) {
        this.a = i;
        this.e = service;
        this.b = f;
        this.c = f2;
        this.d = view;
    }

    @Override // java.lang.Runnable
    public final void run() {
        int i = this.a;
        Service service = this.e;
        float f = this.c;
        View view = this.d;
        float f2 = this.b;
        switch (i) {
            case 0:
                try {
                    if (f2 < 0.0f || f < 0.0f) {
                        view.setPivotX(view.getWidth() / 2.0f);
                        view.setPivotY(view.getHeight() / 2.0f);
                    } else {
                        view.setPivotX(f2);
                        view.setPivotY(f);
                    }
                    RunnableC0022x runnableC0022x = new RunnableC0022x(this, SystemClock.uptimeMillis(), 0);
                    view.setScaleX(0.6f);
                    view.setScaleY(0.5f);
                    view.setAlpha(0.0f);
                    ((RootFloatService) service).ui.post(runnableC0022x);
                } catch (Throwable unused) {
                    return;
                }
                break;
            default:
                try {
                    if (f2 < 0.0f || f < 0.0f) {
                        view.setPivotX(view.getWidth() / 2.0f);
                        view.setPivotY(view.getHeight() / 2.0f);
                    } else {
                        view.setPivotX(f2);
                        view.setPivotY(f);
                    }
                    RunnableC0022x runnableC0022x2 = new RunnableC0022x(this, SystemClock.uptimeMillis(), 1);
                    view.setScaleX(0.6f);
                    view.setScaleY(0.5f);
                    view.setAlpha(0.0f);
                    ((TapService) service).ui.post(runnableC0022x2);
                } catch (Throwable unused2) {
                    return;
                }
                break;
        }
    }
}

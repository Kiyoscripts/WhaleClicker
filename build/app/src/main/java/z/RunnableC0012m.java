package z;

import android.content.ContextWrapper;
import android.os.SystemClock;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import com.lcs.tapper.PointEditActivity;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.TapService;
import java.util.List;

/* JADX INFO: renamed from: z.m, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class RunnableC0012m implements Runnable {
    public final /* synthetic */ int a;
    public final /* synthetic */ Object b;
    public final /* synthetic */ ContextWrapper c;

    public /* synthetic */ RunnableC0012m(ContextWrapper contextWrapper, Object obj, int i) {
        this.a = i;
        this.c = contextWrapper;
        this.b = obj;
    }

    @Override // java.lang.Runnable
    public final void run() {
        int i = this.a;
        ContextWrapper contextWrapper = this.c;
        Object obj = this.b;
        switch (i) {
            case 0:
                ((InputMethodManager) obj).showSoftInput(((PointEditActivity) contextWrapper).etSpeed, 2);
                break;
            case 1:
                try {
                    ((RootFloatService) contextWrapper).ui.post(new RunnableC0024z(this, SystemClock.uptimeMillis(), Math.max(0.6f, ((View) obj).getScaleX()), ((View) obj).getAlpha(), 0));
                } catch (Throwable unused) {
                    ((RootFloatService) contextWrapper).safeRemove((View) obj);
                    return;
                }
                break;
            case 2:
                ((RootFloatService) contextWrapper).showTip((String) obj);
                break;
            case 3:
                RootFloatService rootFloatService = (RootFloatService) contextWrapper;
                LinearLayout linearLayout = (LinearLayout) obj;
                if (rootFloatService.tipView == linearLayout) {
                    rootFloatService.safeRemove(linearLayout);
                    rootFloatService.tipView = null;
                }
                break;
            case 4:
                ((RootFloatService) contextWrapper).rebuildMarks((List) obj);
                break;
            case 5:
                try {
                    ((TapService) contextWrapper).ui.post(new RunnableC0024z(this, SystemClock.uptimeMillis(), Math.max(0.6f, ((View) obj).getScaleX()), ((View) obj).getAlpha(), 1));
                } catch (Throwable unused2) {
                    ((TapService) contextWrapper).safeRemove((View) obj);
                    return;
                }
                break;
            case 6:
                ((TapService) contextWrapper).showTip((String) obj);
                break;
            case 7:
                TapService tapService = (TapService) contextWrapper;
                LinearLayout linearLayout2 = (LinearLayout) obj;
                if (tapService.tipView == linearLayout2) {
                    tapService.safeRemove(linearLayout2);
                    tapService.tipView = null;
                }
                break;
            default:
                ((TapService) contextWrapper).rebuildMarks((List) obj);
                break;
        }
    }
}

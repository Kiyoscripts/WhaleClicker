package z;

import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;
import com.lcs.tapper.MainActivity;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.TapService;

/* JADX INFO: renamed from: z.e, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class RunnableC0004e implements Runnable {
    public final /* synthetic */ int a;
    public final /* synthetic */ boolean b;
    public final /* synthetic */ Object c;

    public /* synthetic */ RunnableC0004e(Object obj, boolean z2, int i) {
        this.a = i;
        this.c = obj;
        this.b = z2;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    @Override // java.lang.Runnable
    public final void run() {
        String str;
        int i = this.a;
        int i2 = 0;
        Object obj = this.c;
        boolean z2 = this.b;
        switch (i) {
            case 0:
                RunnableC0002c runnableC0002c = (RunnableC0002c) obj;
                runnableC0002c.b.runMode = 1;
                MainActivity mainActivity = runnableC0002c.b;
                SharedPreferences.Editor editorEdit = mainActivity.sp.edit();
                if (z2) {
                    editorEdit.putInt("runMode", mainActivity.runMode).apply();
                    mainActivity.stopRootService();
                    mainActivity.enableA11yWithRoot();
                    str = "Using Root, auto-enabled accessibility";
                } else {
                    editorEdit.putInt("runMode", mainActivity.runMode).apply();
                    str = "Root not detected — enable accessibility manually";
                    i2 = 1;
                }
                Toast.makeText(mainActivity, str, i2).show();
                break;
            case 1:
                while (true) {
                    RootFloatService rootFloatService = (RootFloatService) obj;
                    if (i2 < rootFloatService.markDots.size() && i2 < rootFloatService.dotLps.size()) {
                        WindowManager.LayoutParams layoutParams = (WindowManager.LayoutParams) rootFloatService.dotLps.get(i2);
                        int i3 = layoutParams.flags;
                        layoutParams.flags = z2 ? i3 & (-17) : i3 | 16;
                        try {
                            ((RootFloatService) obj).wm.updateViewLayout((View) ((RootFloatService) obj).markDots.get(i2), layoutParams);
                        } catch (Throwable unused) {
                        }
                        i2++;
                    } else {
                        break;
                    }
                }
                break;
            case 2:
                RunnableC0016q runnableC0016q = (RunnableC0016q) obj;
                runnableC0016q.b.execMode = z2 ? 1 : 0;
                runnableC0016q.b.refreshInfo();
                break;
            case 3:
                RunnableC0014o runnableC0014o = (RunnableC0014o) obj;
                ((RootFloatService) runnableC0014o.d).setDotsTouchable(true);
                ContextWrapper contextWrapper = runnableC0014o.d;
                ((RootFloatService) contextWrapper).refreshInfo();
                if (z2) {
                    ((RootFloatService) contextWrapper).toast("All actions completed");
                }
                break;
            case 4:
                RunnableC0014o runnableC0014o2 = (RunnableC0014o) obj;
                ((TapService) runnableC0014o2.d).setDotsTouchable(true);
                ContextWrapper contextWrapper2 = runnableC0014o2.d;
                ((TapService) contextWrapper2).refreshInfo();
                if (z2) {
                    ((TapService) contextWrapper2).toast("All actions completed");
                }
                break;
            default:
                while (true) {
                    TapService tapService = (TapService) obj;
                    if (i2 < tapService.markDots.size() && i2 < tapService.dotLps.size()) {
                        WindowManager.LayoutParams layoutParams2 = (WindowManager.LayoutParams) tapService.dotLps.get(i2);
                        int i4 = layoutParams2.flags;
                        layoutParams2.flags = z2 ? i4 & (-17) : i4 | 16;
                        try {
                            ((TapService) obj).wm.updateViewLayout((View) ((TapService) obj).markDots.get(i2), layoutParams2);
                        } catch (Throwable unused2) {
                        }
                        i2++;
                    } else {
                        break;
                    }
                }
                break;
        }
    }
}

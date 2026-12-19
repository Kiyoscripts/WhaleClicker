package z;

import android.view.View;
import android.widget.FrameLayout;
import com.lcs.tapper.RootFloatService;
import java.util.Iterator;

/* JADX INFO: loaded from: classes.dex */
public final class r implements Runnable {
    public final /* synthetic */ int a;
    public final /* synthetic */ FrameLayout b;
    public final /* synthetic */ RootFloatService c;

    public /* synthetic */ r(RootFloatService rootFloatService, FrameLayout frameLayout, int i) {
        this.a = i;
        this.c = rootFloatService;
        this.b = frameLayout;
    }

    @Override // java.lang.Runnable
    public final void run() {
        int i = this.a;
        RootFloatService rootFloatService = this.c;
        FrameLayout frameLayout = this.b;
        switch (i) {
            case 0:
                rootFloatService.safeRemove(frameLayout);
                Iterator it = rootFloatService.markDots.iterator();
                while (it.hasNext()) {
                    ((View) it.next()).setAlpha(1.0f);
                }
                break;
            case 1:
                rootFloatService.safeRemove(frameLayout);
                break;
            case 2:
                rootFloatService.safeRemove(frameLayout);
                break;
            case 3:
                rootFloatService.safeRemove(frameLayout);
                break;
            case 4:
                rootFloatService.safeRemove(frameLayout);
                break;
            case 5:
                rootFloatService.safeRemove(frameLayout);
                break;
            case 6:
                rootFloatService.safeRemove(frameLayout);
                break;
            default:
                rootFloatService.safeRemove(frameLayout);
                break;
        }
    }
}

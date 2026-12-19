package z;

import android.view.View;
import android.widget.FrameLayout;
import com.lcs.tapper.TapService;
import java.util.Iterator;

/* JADX INFO: loaded from: classes.dex */
public final class L implements Runnable {
    public final /* synthetic */ int a;
    public final /* synthetic */ FrameLayout b;
    public final /* synthetic */ TapService c;

    public /* synthetic */ L(TapService tapService, FrameLayout frameLayout, int i) {
        this.a = i;
        this.c = tapService;
        this.b = frameLayout;
    }

    @Override // java.lang.Runnable
    public final void run() {
        int i = this.a;
        FrameLayout frameLayout = this.b;
        TapService tapService = this.c;
        switch (i) {
            case 0:
                tapService.safeRemove(frameLayout);
                break;
            case 1:
                tapService.safeRemove(frameLayout);
                break;
            case 2:
                tapService.safeRemove(frameLayout);
                break;
            case 3:
                tapService.safeRemove(frameLayout);
                break;
            case 4:
                tapService.safeRemove(frameLayout);
                break;
            case 5:
                tapService.safeRemove(frameLayout);
                break;
            case 6:
                tapService.safeRemove(frameLayout);
                break;
            case 7:
                tapService.safeRemove(frameLayout);
                break;
            case 8:
                tapService.safeRemove(frameLayout);
                break;
            case 9:
                tapService.safeRemove(frameLayout);
                break;
            default:
                tapService.safeRemove(frameLayout);
                Iterator it = tapService.markDots.iterator();
                while (it.hasNext()) {
                    ((View) it.next()).setAlpha(1.0f);
                }
                break;
        }
    }
}

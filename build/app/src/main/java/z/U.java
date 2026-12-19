package z;

import android.view.View;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class U implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ Object b;
    public final /* synthetic */ TapService c;

    public /* synthetic */ U(TapService tapService, Object obj, int i) {
        this.a = i;
        this.c = tapService;
        this.b = obj;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        int i = this.a;
        Object obj = this.b;
        TapService tapService = this.c;
        switch (i) {
            case 0:
                tapService.editField = 0;
                int i2 = tapService.interval;
                int i3 = ((a0) obj).f;
                if (i3 > 0) {
                    i2 = i3;
                }
                tapService.editBuf = String.valueOf(i2);
                tapService.refreshField();
                break;
            case 1:
                tapService.editField = 1;
                tapService.editBuf = String.valueOf(((a0) obj).g);
                tapService.refreshField();
                break;
            case 2:
                tapService.editField = 2;
                tapService.editBuf = String.valueOf(((a0) obj).a());
                tapService.refreshField();
                break;
            default:
                tapService.closeKwDialog();
                Runnable runnable = (Runnable) obj;
                if (runnable != null) {
                    runnable.run();
                }
                break;
        }
    }
}

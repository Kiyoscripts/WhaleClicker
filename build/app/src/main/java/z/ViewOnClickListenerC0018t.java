package z;

import android.view.View;
import com.lcs.tapper.RootFloatService;

/* JADX INFO: renamed from: z.t, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class ViewOnClickListenerC0018t implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ H b;
    public final /* synthetic */ RootFloatService c;

    public /* synthetic */ ViewOnClickListenerC0018t(RootFloatService rootFloatService, int i, H h) {
        this.a = i;
        this.c = rootFloatService;
        this.b = h;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        int i = this.a;
        H h = this.b;
        RootFloatService rootFloatService = this.c;
        switch (i) {
            case 0:
                rootFloatService.editField = 0;
                int i2 = rootFloatService.interval;
                int i3 = h.f;
                if (i3 > 0) {
                    i2 = i3;
                }
                rootFloatService.editBuf = String.valueOf(i2);
                rootFloatService.refreshField();
                break;
            case 1:
                rootFloatService.editField = 1;
                rootFloatService.editBuf = String.valueOf(h.g);
                rootFloatService.refreshField();
                break;
            case 2:
                rootFloatService.editField = 2;
                rootFloatService.editBuf = String.valueOf(h.a());
                rootFloatService.refreshField();
                break;
            default:
                rootFloatService.editField = 3;
                rootFloatService.editBuf = String.valueOf(h.i);
                rootFloatService.refreshField();
                break;
        }
    }
}

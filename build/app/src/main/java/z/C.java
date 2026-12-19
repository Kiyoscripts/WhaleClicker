package z;

import android.view.View;
import com.lcs.tapper.RootFloatService;

/* JADX INFO: loaded from: classes.dex */
public final class C implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ RootFloatService b;

    public /* synthetic */ C(RootFloatService rootFloatService, int i) {
        this.a = i;
        this.b = rootFloatService;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        int i = this.a;
        RootFloatService rootFloatService = this.b;
        switch (i) {
            case 0:
                break;
            case 1:
                rootFloatService.closeRecDetail();
                rootFloatService.openRecParams();
                break;
            case 2:
                rootFloatService.finishRecording(true);
                break;
            case 3:
                rootFloatService.finishRecording(false);
                break;
            case 4:
                rootFloatService.closeMenu();
                break;
            default:
                rootFloatService.closeMenu();
                break;
        }
    }
}

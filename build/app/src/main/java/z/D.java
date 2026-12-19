package z;

import android.view.View;
import android.widget.Button;
import com.lcs.tapper.RootFloatService;

/* JADX INFO: loaded from: classes.dex */
public final class D implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ String b;
    public final /* synthetic */ Button c;
    public final /* synthetic */ RootFloatService d;

    public /* synthetic */ D(RootFloatService rootFloatService, String str, Button button, int i) {
        this.a = i;
        this.d = rootFloatService;
        this.b = str;
        this.c = button;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        int i = this.a;
        Button button = this.c;
        String str = this.b;
        RootFloatService rootFloatService = this.d;
        switch (i) {
            case 0:
                float fNextScale = rootFloatService.nextScale(rootFloatService.curScaleOf(str));
                rootFloatService.setRecParam(str, fNextScale, rootFloatService.curLoopOf(str));
                button.setText("Combo speed  " + rootFloatService.fmtScale(fNextScale));
                break;
            default:
                int iNextLoop = rootFloatService.nextLoop(rootFloatService.curLoopOf(str));
                rootFloatService.setRecParam(str, rootFloatService.curScaleOf(str), iNextLoop);
                button.setText("Combo count  " + rootFloatService.fmtLoop(iNextLoop));
                break;
        }
    }
}

package z;

import android.view.View;
import android.widget.Button;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class Y implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ String b;
    public final /* synthetic */ Button c;
    public final /* synthetic */ TapService d;

    public /* synthetic */ Y(TapService tapService, String str, Button button, int i) {
        this.a = i;
        this.d = tapService;
        this.b = str;
        this.c = button;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        int i = this.a;
        Button button = this.c;
        String str = this.b;
        TapService tapService = this.d;
        switch (i) {
            case 0:
                float fNextScale = tapService.nextScale(tapService.curScaleOf(str));
                tapService.setRecParam(str, fNextScale, tapService.curLoopOf(str));
                button.setText("Combo speed  " + tapService.fmtScale(fNextScale));
                break;
            default:
                int iNextLoop = tapService.nextLoop(tapService.curLoopOf(str));
                tapService.setRecParam(str, tapService.curScaleOf(str), iNextLoop);
                button.setText("Combo count  " + tapService.fmtLoop(iNextLoop));
                break;
        }
    }
}

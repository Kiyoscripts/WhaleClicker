package z;

import android.view.View;
import android.widget.TextView;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class O implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ int b;
    public final /* synthetic */ String c;
    public final /* synthetic */ int d;
    public final /* synthetic */ int e;
    public final /* synthetic */ TextView f;
    public final /* synthetic */ TapService g;

    public /* synthetic */ O(TapService tapService, int i, String str, int i2, int i3, TextView textView, int i4) {
        this.a = i4;
        this.g = tapService;
        this.b = i;
        this.c = str;
        this.d = i2;
        this.e = i3;
        this.f = textView;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        int i = this.a;
        TextView textView = this.f;
        int i2 = this.b;
        int i3 = this.e;
        String str = this.c;
        int i4 = this.d;
        TapService tapService = this.g;
        switch (i) {
            case 0:
                int iMax = Math.max(i2, tapService.sp.getInt(str, i4) - i3);
                tapService.sp.edit().putInt(str, iMax).apply();
                textView.setText(iMax + "ms");
                break;
            default:
                int iMin = Math.min(i2, tapService.sp.getInt(str, i4) + i3);
                tapService.sp.edit().putInt(str, iMin).apply();
                textView.setText(iMin + "ms");
                break;
        }
    }
}

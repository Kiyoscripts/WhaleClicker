package z;

import android.view.View;
import android.widget.Toast;
import com.lcs.tapper.PointEditActivity;
import com.lcs.tapper.TapService;

/* JADX INFO: renamed from: z.l, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class ViewOnClickListenerC0011l implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ PointEditActivity b;

    public /* synthetic */ ViewOnClickListenerC0011l(PointEditActivity pointEditActivity, int i) {
        this.a = i;
        this.b = pointEditActivity;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        int i = this.a;
        PointEditActivity pointEditActivity = this.b;
        switch (i) {
            case 0:
                int i2 = pointEditActivity.read(pointEditActivity.etSpeed, 50, 20000);
                int i3 = pointEditActivity.read(pointEditActivity.etTimes, 0, 999);
                if (i2 >= 0 && i3 >= 0) {
                    TapService.putAt(pointEditActivity.index, i2, i3);
                    pointEditActivity.finish();
                } else {
                    Toast.makeText(pointEditActivity, "Speed 50–20000, Count 0–999", 0).show();
                }
                break;
            case 1:
                TapService.removeAt(pointEditActivity.index);
                pointEditActivity.finish();
                break;
            default:
                pointEditActivity.finish();
                break;
        }
    }
}

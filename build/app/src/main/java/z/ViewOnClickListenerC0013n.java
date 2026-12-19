package z;

import android.app.Activity;
import android.view.View;
import com.lcs.tapper.RenameProfileActivity;
import com.lcs.tapper.TicketWordActivity;

/* JADX INFO: renamed from: z.n, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class ViewOnClickListenerC0013n implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ Activity b;

    public /* synthetic */ ViewOnClickListenerC0013n(Activity activity, int i) {
        this.a = i;
        this.b = activity;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        int i = this.a;
        Activity activity = this.b;
        switch (i) {
            case 0:
                ((RenameProfileActivity) activity).finish();
                break;
            default:
                ((TicketWordActivity) activity).finish();
                break;
        }
    }
}

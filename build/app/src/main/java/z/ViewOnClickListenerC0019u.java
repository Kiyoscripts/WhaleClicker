package z;

import android.app.Service;
import android.view.View;
import android.widget.EditText;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.TapService;
import java.util.List;

/* JADX INFO: renamed from: z.u, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class ViewOnClickListenerC0019u implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ int b;
    public final /* synthetic */ Object c;
    public final /* synthetic */ Service d;

    public /* synthetic */ ViewOnClickListenerC0019u(Service service, int i, Object obj, int i2) {
        this.a = i2;
        this.d = service;
        this.b = i;
        this.c = obj;
    }

    public /* synthetic */ ViewOnClickListenerC0019u(TapService tapService, Object obj, int i, int i2) {
        this.a = i2;
        this.d = tapService;
        this.c = obj;
        this.b = i;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        int i = this.a;
        int i2 = this.b;
        Object obj = this.c;
        Service service = this.d;
        switch (i) {
            case 0:
                ((RootFloatService) service).commitField(i2, (H) obj);
                break;
            case 1:
                TapService tapService = (TapService) service;
                tapService.setZoneKeyword(i2, ((EditText) obj).getText().toString().trim());
                tapService.closeKwDialog();
                tapService.openTicketPanel();
                break;
            case 2:
                ((TapService) service).commitField(i2, (a0) obj);
                break;
            default:
                List list = (List) obj;
                if (((int[]) list.get(i2)).length >= 5 && ((int[]) list.get(i2))[4] == 1) {
                    ((TapService) service).toast("This is a plain tap marker — no keyword needed");
                } else {
                    ((TapService) service).showZoneInput(i2);
                }
                break;
        }
    }
}

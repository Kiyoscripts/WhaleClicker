package z;

import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class N implements View.OnTouchListener {
    public final /* synthetic */ FrameLayout a;
    public final /* synthetic */ TapService b;

    public N(TapService tapService, FrameLayout frameLayout) {
        this.b = tapService;
        this.a = frameLayout;
    }

    @Override // android.view.View.OnTouchListener
    public final boolean onTouch(View view, MotionEvent motionEvent) {
        if (motionEvent.getActionMasked() == 1) {
            int rawX = (int) motionEvent.getRawX();
            int rawY = (int) motionEvent.getRawY();
            TapService tapService = this.b;
            String string = tapService.sp.getString("ticket_zones", "");
            if (string.length() > 0 && !string.endsWith(";")) {
                string = string.concat(";");
            }
            tapService.sp.edit().putString("ticket_zones", string + rawX + "," + rawY + "," + rawX + "," + rawY + ",,1;").apply();
            tapService.ticketPickLayer = null; // [WAVE9] the field tracks the layer; clear it on success
            tapService.safeRemove(this.a);
            StringBuilder sb = new StringBuilder("Tap point added (");
            sb.append(rawX);
            sb.append(", ");
            sb.append(rawY);
            sb.append(")");
            tapService.toast(sb.toString());
            tapService.ui.postDelayed(new RunnableC0005f(this, 5), 260L);
        }
        return true;
    }
}

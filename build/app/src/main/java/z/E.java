package z;

import android.app.Service;
import android.view.MotionEvent;
import android.view.View;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class E implements View.OnTouchListener {
    public final /* synthetic */ int a;
    public float b;
    public float c;
    public long d;
    public float e;
    public final /* synthetic */ Service f;

    public /* synthetic */ E(Service service, int i) {
        this.a = i;
        this.f = service;
    }

    @Override // android.view.View.OnTouchListener
    public final boolean onTouch(View view, MotionEvent motionEvent) {
        float fMax;
        H h;
        float fMax2;
        a0 a0Var;
        int i = this.a;
        Service service = this.f;
        switch (i) {
            case 0:
                int actionMasked = motionEvent.getActionMasked();
                if (actionMasked != 0) {
                    if (actionMasked == 1) {
                        long jCurrentTimeMillis = System.currentTimeMillis();
                        long j = this.d;
                        long j2 = jCurrentTimeMillis - j;
                        RootFloatService rootFloatService = (RootFloatService) service;
                        float fMax3 = Math.max(0L, j - rootFloatService.recLast);
                        int i2 = (int) this.b;
                        int i3 = (int) this.c;
                        int iMin = (int) Math.min(20000.0f, Math.max(50.0f, fMax3));
                        if (this.e > rootFloatService.dp(24.0f)) {
                            h = new H(1, i2, i3, (int) motionEvent.getRawX(), (int) motionEvent.getRawY(), iMin, 1, (int) Math.max(50L, Math.min(3000L, j2)), 0);
                        } else {
                            h = j2 >= 500 ? new H(3, i2, i3, 0, 0, iMin, 1, (int) Math.max(500L, Math.min(9000L, j2)), 0) : new H(0, i2, i3, 0, 0, iMin, 1, (int) Math.max(30L, Math.min(300L, j2)), 0);
                        }
                        rootFloatService.recBuf.add(h);
                        rootFloatService.recLast = System.currentTimeMillis();
                        if (rootFloatService.recTip != null) {
                            rootFloatService.recTip.setText("Recording · " + rootFloatService.recBuf.size() + " actions");
                        }
                    } else {
                        if (actionMasked != 2) {
                            return false;
                        }
                        fMax = Math.max(this.e, (float) Math.hypot(motionEvent.getRawX() - this.b, motionEvent.getRawY() - this.c));
                    }
                    return true;
                }
                this.b = motionEvent.getRawX();
                this.c = motionEvent.getRawY();
                this.d = System.currentTimeMillis();
                fMax = 0.0f;
                this.e = fMax;
                return true;
            default:
                int actionMasked2 = motionEvent.getActionMasked();
                if (actionMasked2 != 0) {
                    if (actionMasked2 == 1) {
                        long jCurrentTimeMillis2 = System.currentTimeMillis();
                        long j3 = this.d;
                        long j4 = jCurrentTimeMillis2 - j3;
                        TapService tapService = (TapService) service;
                        float fMax4 = Math.max(0L, j3 - tapService.recLast);
                        int i4 = (int) this.b;
                        int i5 = (int) this.c;
                        int iMin2 = (int) Math.min(20000.0f, Math.max(50.0f, fMax4));
                        if (this.e > tapService.dp(24.0f)) {
                            a0Var = new a0(1, i4, i5, (int) motionEvent.getRawX(), (int) motionEvent.getRawY(), iMin2, 1, (int) Math.max(50L, Math.min(3000L, j4)), 0);
                        } else {
                            a0Var = j4 >= 500 ? new a0(3, i4, i5, 0, 0, iMin2, 1, (int) Math.max(500L, Math.min(9000L, j4)), 0) : new a0(0, i4, i5, 0, 0, iMin2, 1, (int) Math.max(30L, Math.min(300L, j4)), 0);
                        }
                        tapService.recBuf.add(a0Var);
                        tapService.recLast = System.currentTimeMillis();
                        if (tapService.recTip != null) {
                            tapService.recTip.setText("Recording · " + tapService.recBuf.size() + " actions");
                        }
                    } else {
                        if (actionMasked2 != 2) {
                            return false;
                        }
                        fMax2 = Math.max(this.e, (float) Math.hypot(motionEvent.getRawX() - this.b, motionEvent.getRawY() - this.c));
                    }
                    return true;
                }
                this.b = motionEvent.getRawX();
                this.c = motionEvent.getRawY();
                this.d = System.currentTimeMillis();
                fMax2 = 0.0f;
                this.e = fMax2;
                return true;
        }
    }
}

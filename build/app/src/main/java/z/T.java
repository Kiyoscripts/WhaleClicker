package z;

import android.app.Service;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class T implements View.OnTouchListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ int b;
    public final /* synthetic */ Service c;

    public /* synthetic */ T(Service service, int i, int i2) {
        this.a = i2;
        this.c = service;
        this.b = i;
    }

    @Override // android.view.View.OnTouchListener
    public final boolean onTouch(View view, MotionEvent motionEvent) {
        int i = 0;
        switch (this.a) {
            case 0:
                if (motionEvent.getActionMasked() == 1) {
                    String strTextAt = ((TapService) this.c).textAt((int) motionEvent.getRawX(), (int) motionEvent.getRawY());
                    if (strTextAt == null || strTextAt.trim().length() <= 0) {
                        ((TapService) this.c).toast("Couldn't read text here — try another spot");
                    } else {
                        synchronized (((TapService) this.c).acts) {
                            int i2 = this.b;
                            if (i2 >= 0 && i2 < ((TapService) this.c).acts.size()) {
                                ((a0) ((TapService) this.c).acts.get(this.b)).j = strTextAt.trim();
                            }
                        }
                        ((TapService) this.c).save();
                        ((TapService) this.c).refreshMarks();
                        ((TapService) this.c).refreshInfo();
                        ((TapService) this.c).toast("Keyword:" + strTextAt.trim());
                    }
                    ((TapService) this.c).closeKeywordPick();
                }
                return true;
            case 1:
                if (motionEvent.getActionMasked() == 1) {
                    int rawX = (int) motionEvent.getRawX();
                    int rawY = (int) motionEvent.getRawY();
                    TapService tapService = (TapService) this.c;
                    tapService.pending.add(new int[]{rawX, rawY});
                    tapService.flashPoint((FrameLayout) view, rawX, rawY);
                    int i3 = this.b;
                    if (i3 == 1) {
                        i = 2;
                    } else {
                        if (i3 == 0 || i3 == 1 || i3 == 2 || i3 == 3 || i3 == 4) {
                            i = 1;
                        }
                    }
                    int size = tapService.pending.size();
                    tapService.updatePickTip(i3);
                    if (size >= i) {
                        tapService.finishPick(i3);
                    }
                }
                return true;
            default:
                if (motionEvent.getActionMasked() == 1) {
                    int rawX2 = (int) motionEvent.getRawX();
                    int rawY2 = (int) motionEvent.getRawY();
                    RootFloatService rootFloatService = (RootFloatService) this.c;
                    rootFloatService.pending.add(new int[]{rawX2, rawY2});
                    rootFloatService.flashPoint((FrameLayout) view, rawX2, rawY2);
                    int i4 = this.b;
                    if (i4 == 1) {
                        i = 2;
                    } else {
                        if (i4 == 0 || i4 == 1 || i4 == 2 || i4 == 3 || i4 == 4) {
                            i = 1;
                        }
                    }
                    int size2 = rootFloatService.pending.size();
                    rootFloatService.updatePickTip(i4);
                    if (size2 >= i) {
                        rootFloatService.finishPick(i4);
                    }
                }
                return true;
        }
    }
}

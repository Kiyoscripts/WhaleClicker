package z;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.TapService;
import java.util.ArrayList;
import java.util.Iterator;

/* JADX INFO: loaded from: classes.dex */
public final class J extends View {
    public final /* synthetic */ int a = 0;
    public final ArrayList b;
    public final Paint c;

    public J(RootFloatService rootFloatService, Context context) {
        super(context);
        this.b = new ArrayList();
        new Paint(1);
        Paint paint = new Paint(1);
        Paint paint2 = new Paint(1);
        this.c = paint2;
        Paint paint3 = new Paint(1);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(rootFloatService.dp(3.0f));
        paint.setColor(-1426063361);
        paint2.setStyle(Paint.Style.STROKE);
        paint2.setStrokeWidth(rootFloatService.dp(3.0f));
        paint2.setColor(-1726323969);
        paint3.setColor(-218103809);
        paint3.setTextAlign(Paint.Align.CENTER);
        paint3.setTypeface(Typeface.DEFAULT_BOLD);
        paint3.setTextSize(rootFloatService.dp(11.0f));
        setClickable(false);
        setFocusable(false);
    }

    public J(TapService tapService, Context context) {
        super(context);
        this.b = new ArrayList();
        new Paint(1);
        Paint paint = new Paint(1);
        Paint paint2 = new Paint(1);
        this.c = paint2;
        Paint paint3 = new Paint(1);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(tapService.dp(3.0f));
        paint.setColor(-1426063361);
        paint2.setStyle(Paint.Style.STROKE);
        paint2.setStrokeWidth(tapService.dp(3.0f));
        paint2.setColor(-1726323969);
        paint3.setColor(-218103809);
        paint3.setTextAlign(Paint.Align.CENTER);
        paint3.setTypeface(Typeface.DEFAULT_BOLD);
        paint3.setTextSize(tapService.dp(11.0f));
        setClickable(false);
        setFocusable(false);
    }

    @Override // android.view.View
    public final void onDraw(Canvas canvas) {
        Paint paint = this.c;
        ArrayList<H> arrayList = this.b;
        switch (this.a) {
            case 0:
                for (H h : arrayList) {
                    if (h.a == 1) {
                        canvas.drawLine(h.b, h.c, h.d, h.e, paint);
                    }
                }
                break;
            default:
                Iterator it = arrayList.iterator();
                while (it.hasNext()) {
                    a0 a0Var = (a0) it.next();
                    if (a0Var.a == 1) {
                        canvas.drawLine(a0Var.b, a0Var.c, a0Var.d, a0Var.e, paint);
                    }
                }
                break;
        }
    }
}

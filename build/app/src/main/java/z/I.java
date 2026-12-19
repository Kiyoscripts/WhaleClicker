package z;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import com.lcs.tapper.RootFloatService;

/* JADX INFO: loaded from: classes.dex */
public final class I extends View {
    public final Paint a;
    public float b;
    public float c;
    public float d;
    public float e;

    public I(RootFloatService rootFloatService, Context context) {
        super(context);
        Paint paint = new Paint(1);
        this.a = paint;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(rootFloatService.dp(3.0f));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(-1726323969);
        setClickable(false);
        setFocusable(false);
    }

    @Override // android.view.View
    public final void onDraw(Canvas canvas) {
        canvas.drawLine(this.b, this.c, this.d, this.e, this.a);
    }
}

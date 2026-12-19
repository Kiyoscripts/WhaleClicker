package z;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class d0 extends View {
    public final Rect a;
    public final Paint b;
    public final /* synthetic */ TapService c;

    /* JADX WARN: 'super' call moved to the top of the method (can break code semantics) */
    public d0(TapService tapService, Context context) {
        super(context);
        this.c = tapService;
        this.a = new Rect();
        this.b = new Paint(1);
    }

    @Override // android.view.View
    public final void onDraw(Canvas canvas) {
        Paint paint = this.b;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(857367295);
        Rect rect = this.a;
        canvas.drawRect(rect, paint);
        paint.setStyle(Paint.Style.STROKE);
        TapService tapService = this.c;
        paint.setStrokeWidth(tapService.dp(2.0f));
        paint.setColor(-15047937);
        canvas.drawRect(rect, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(-15658216);
        canvas.drawCircle(rect.centerX(), rect.centerY(), tapService.dp(5.0f), paint);
        paint.setColor(-1);
        canvas.drawCircle(rect.centerX(), rect.centerY(), tapService.dp(2.0f), paint);
    }
}

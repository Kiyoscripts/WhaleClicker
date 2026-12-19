package z;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class b0 extends View {
    public String a;
    public final Paint b;
    public final /* synthetic */ TapService c;

    /* JADX WARN: 'super' call moved to the top of the method (can break code semantics) */
    public b0(TapService tapService, Context context) {
        super(context);
        this.c = tapService;
        this.a = "";
        this.b = new Paint(1);
    }

    @Override // android.view.View
    public final void onDraw(Canvas canvas) {
        float width = getWidth() / 2.0f;
        float height = getHeight() / 2.0f;
        float fMin = Math.min(width, height);
        TapService tapService = this.c;
        float fDp = fMin - tapService.dp(3.0f);
        Paint paint = this.b;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(tapService.dp(1.2f));
        paint.setColor(-233762024);
        canvas.drawCircle(width, height, fDp, paint);
        float f = fDp * 0.42f;
        float f2 = height - fDp;
        canvas.drawLine(width, f2 - tapService.dp(1.0f), width, f2 + f, paint);
        float f3 = height + fDp;
        canvas.drawLine(width, f3 - f, width, f3 + tapService.dp(1.0f), paint);
        float f4 = width - fDp;
        canvas.drawLine(f4 - tapService.dp(1.0f), height, f4 + f, height, paint);
        float f5 = width + fDp;
        canvas.drawLine(f5 - f, height, f5 + tapService.dp(1.0f), height, paint);
        String str = this.a;
        if (str == null || str.length() <= 0) {
            return;
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(-134217729);
        canvas.drawCircle(width, height, fDp * 0.62f, paint);
        paint.setColor(-15658216);
        paint.setTextSize(tapService.dp(8.5f));
        paint.setFakeBoldText(true);
        paint.setTextAlign(Paint.Align.CENTER);
        Paint.FontMetrics fontMetrics = paint.getFontMetrics();
        canvas.drawText(this.a, width, height - ((fontMetrics.ascent + fontMetrics.descent) / 2.0f), paint);
        paint.setFakeBoldText(false);
    }
}

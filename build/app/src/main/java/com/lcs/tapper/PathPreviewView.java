package com.lcs.tapper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import java.util.Collections;
import java.util.List;

/**
 * [V3] Lightweight non-touchable overlay View drawing subtle dashed arrows between consecutive
 * tap targets ({@code 1 → 2 → 3 → …}) so multi-step sequences are visually readable.
 */
public final class PathPreviewView extends View {

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrowPath = new Path();
    private List<int[]> points = Collections.emptyList();

    public PathPreviewView(Context ctx) {
        super(ctx);
        ThemePalette p = ThemePalette.of(ctx);
        float density = ctx.getResources().getDisplayMetrics().density;

        linePaint.setColor(p.accent);
        linePaint.setAlpha(170);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2.2f * density);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setPathEffect(new DashPathEffect(new float[]{8f * density, 6f * density}, 0f));

        arrowPaint.setColor(p.accent);
        arrowPaint.setAlpha(210);
        arrowPaint.setStyle(Paint.Style.FILL);
    }

    /** Set ordered list of {@code {x, y}} screen coordinates and redraw. */
    public void setPoints(List<int[]> pts) {
        this.points = pts == null ? Collections.emptyList() : pts;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (points.size() < 2) {
            return;
        }
        float headLen = 9f * getResources().getDisplayMetrics().density;
        for (int i = 0; i < points.size() - 1; i++) {
            int[] a = points.get(i);
            int[] b = points.get(i + 1);
            if (a == null || b == null || a.length < 2 || b.length < 2) {
                continue;
            }
            float x1 = a[0], y1 = a[1];
            float x2 = b[0], y2 = b[1];
            canvas.drawLine(x1, y1, x2, y2, linePaint);

            double angle = Math.atan2(y2 - y1, x2 - x1);
            float mx = (x1 + x2) * 0.5f;
            float my = (y1 + y2) * 0.5f;
            arrowPath.reset();
            arrowPath.moveTo(mx + (float) (Math.cos(angle) * headLen * 0.6),
                    my + (float) (Math.sin(angle) * headLen * 0.6));
            arrowPath.lineTo(mx - (float) (Math.cos(angle - 0.55) * headLen),
                    my - (float) (Math.sin(angle - 0.55) * headLen));
            arrowPath.lineTo(mx - (float) (Math.cos(angle + 0.55) * headLen),
                    my - (float) (Math.sin(angle + 0.55) * headLen));
            arrowPath.close();
            canvas.drawPath(arrowPath, arrowPaint);
        }
    }
}

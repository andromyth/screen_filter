package com.andromyth.screenfilter;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

public class OverlayView extends View {
    private final Paint paint = new Paint();
    private int tintR = 255;
    private int tintG = 167;
    private int tintB = 87;
    private float tintAlpha = 0f;
    private float dimAlpha = 0f;

    public OverlayView(Context context) {
        super(context);
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
        paint.setStyle(Paint.Style.FILL);
    }

    public void setFilter(int r, int g, int b, float tintAlpha, float dimAlpha) {
        this.tintR = r;
        this.tintG = g;
        this.tintB = b;
        this.tintAlpha = clamp(tintAlpha);
        this.dimAlpha = clamp(dimAlpha);
        invalidate();
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        // Tint first, then dim: out = (1 - d) * [(1 - a) * src + a * C]
        if (tintAlpha > 0f) {
            paint.setColor(Color.argb((int) (tintAlpha * 255f), tintR, tintG, tintB));
            canvas.drawPaint(paint);
        }
        if (dimAlpha > 0f) {
            paint.setColor(Color.argb((int) (dimAlpha * 255f), 0, 0, 0));
            canvas.drawPaint(paint);
        }
    }
}

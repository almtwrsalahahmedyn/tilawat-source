package com.example.tilawat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

public class WheelView extends View {
    private static final int SECTORS = 60;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[] colors = {
            0xFF0288D1, 0xFF03A9F4, 0xFFFFFFFF, 0xFFE1F5FE, 0xFF4FC3F7
    };

    public WheelView(Context c) { super(c); }
    public WheelView(Context c, AttributeSet a) { super(c, a); }
    public WheelView(Context c, AttributeSet a, int d) { super(c, a, d); }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        float cx = w / 2f;
        float cy = h / 2f;
        float radius = Math.min(cx, cy);
        float angle = (float) (Math.PI * 2 / SECTORS);

        for (int i = 0; i < SECTORS; i++) {
            paint.setColor(colors[i % colors.length]);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawArc(
                    cx - radius, cy - radius,
                    cx + radius, cy + radius,
                    (float) Math.toDegrees(i * angle),
                    (float) Math.toDegrees(angle),
                    true,
                    paint
            );
        }
    }
}

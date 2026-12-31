package com.assistanttranslatebubble.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.widget.FrameLayout;

final class GlassBubbleView extends FrameLayout {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glyphPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path diamond = new Path();
    private final RectF frame = new RectF();
    private boolean screenshotMode;

    GlassBubbleView(Context context) {
        super(context);
        setWillNotDraw(false);
        setClipChildren(false);
        setClipToPadding(false);
        fillPaint.setColor(Color.argb(128, 112, 118, 126));
        glyphPaint.setColor(Color.argb(218, 246, 247, 249));
        strokePaint.setColor(Color.argb(218, 246, 247, 249));
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
    }

    /** Switches the glyph: a diamond for translate, a viewfinder for screenshot. */
    void setScreenshotMode(boolean screenshotMode) {
        if (this.screenshotMode != screenshotMode) {
            this.screenshotMode = screenshotMode;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float size = Math.min(getWidth(), getHeight());
        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        canvas.drawCircle(centerX, centerY, size / 2f, fillPaint);

        // Glyph dimensions are proportional so they follow the configurable bubble size.
        if (screenshotMode) {
            drawViewfinder(canvas, centerX, centerY, size);
        } else {
            drawDiamond(canvas, centerX, centerY, size * 0.098f);
        }
    }

    private void drawDiamond(Canvas canvas, float centerX, float centerY, float radius) {
        diamond.reset();
        diamond.moveTo(centerX, centerY - radius);
        diamond.lineTo(centerX + radius, centerY);
        diamond.lineTo(centerX, centerY + radius);
        diamond.lineTo(centerX - radius, centerY);
        diamond.close();
        canvas.drawPath(diamond, glyphPaint);
    }

    private void drawViewfinder(Canvas canvas, float centerX, float centerY, float size) {
        float half = size * 0.15f;
        float corner = half * 0.55f;
        strokePaint.setStrokeWidth(size * 0.036f);
        frame.set(centerX - half, centerY - half, centerX + half, centerY + half);

        // Four corner brackets.
        canvas.drawLine(frame.left, frame.top, frame.left + corner, frame.top, strokePaint);
        canvas.drawLine(frame.left, frame.top, frame.left, frame.top + corner, strokePaint);
        canvas.drawLine(frame.right, frame.top, frame.right - corner, frame.top, strokePaint);
        canvas.drawLine(frame.right, frame.top, frame.right, frame.top + corner, strokePaint);
        canvas.drawLine(frame.left, frame.bottom, frame.left + corner, frame.bottom, strokePaint);
        canvas.drawLine(frame.left, frame.bottom, frame.left, frame.bottom - corner, strokePaint);
        canvas.drawLine(frame.right, frame.bottom, frame.right - corner, frame.bottom, strokePaint);
        canvas.drawLine(frame.right, frame.bottom, frame.right, frame.bottom - corner, strokePaint);

        canvas.drawCircle(centerX, centerY, size * 0.04f, glyphPaint);
    }
}

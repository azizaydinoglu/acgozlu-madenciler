package com.madenciler.oyun;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * Cocuklar icin ozel cizilmis, Android 5.1 Lollipop'ta 60 FPS akici calisan
 * cizgi film tarzi magara karti goruntuleyicisi (Elmas, Sandik, Mesale, Tuzak, Cokus).
 */
public class CaveCardView extends View {

    public static final String MODE_TORCH = "TORCH";
    public static final String MODE_GEM = "GEM";
    public static final String MODE_CHEST = "CHEST";
    public static final String MODE_TRAP = "TRAP";
    public static final String MODE_COLLAPSE = "COLLAPSE";
    public static final String MODE_CAMP = "CAMP";

    private String mode = MODE_TORCH;
    private String badgeText = "";
    private String centerEmoji = "\uD83D\uDD26";

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    private float animPhase = 0f;
    private boolean animating = false;

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            if (!animating) return;
            animPhase += 0.08f;
            if (animPhase > 628f) animPhase = 0f;
            invalidate();
            postDelayed(this, 33); // ~30 FPS, E-Tab 5 icin cok hafif
        }
    };

    public CaveCardView(Context context) {
        super(context);
        init();
    }

    public CaveCardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CaveCardView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
    }

    public void setCardVisual(String mode, String emoji, String badgeText) {
        this.mode = mode != null ? mode : MODE_TORCH;
        this.centerEmoji = emoji != null ? emoji : "\uD83D\uDD26";
        this.badgeText = badgeText != null ? badgeText : "";
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        animating = true;
        removeCallbacks(tickRunnable);
        post(tickRunnable);
    }

    @Override
    protected void onDetachedFromWindow() {
        animating = false;
        removeCallbacks(tickRunnable);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float cx = w / 2f;
        float cy = h / 2f;
        float r = Math.min(w, h) * 0.42f;

        if (MODE_GEM.equals(mode)) {
            drawSunburst(canvas, cx, cy, r * 1.15f, Color.argb(55, 56, 217, 255));
            drawSparkles(canvas, cx, cy, r * 1.05f, Color.rgb(255, 232, 120));
            drawCrystalDiamond(canvas, cx, cy, r * 0.88f);
            if (!badgeText.isEmpty()) {
                drawValuePill(canvas, cx, cy + r * 0.78f, badgeText, Color.rgb(255, 201, 60), Color.rgb(19, 23, 43));
            }
        } else if (MODE_CHEST.equals(mode)) {
            drawSunburst(canvas, cx, cy, r * 1.2f, Color.argb(75, 255, 201, 60));
            drawSparkles(canvas, cx, cy, r * 1.1f, Color.WHITE);
            drawTreasureChest(canvas, cx, cy, r * 0.9f);
            if (!badgeText.isEmpty()) {
                drawValuePill(canvas, cx, cy + r * 0.80f, badgeText, Color.rgb(255, 201, 60), Color.rgb(45, 25, 0));
            }
        } else if (MODE_TRAP.equals(mode)) {
            float pulse = 1f + 0.06f * (float) Math.sin(animPhase * 2.5f);
            drawWarningShield(canvas, cx, cy, r * 0.95f * pulse, Color.rgb(255, 71, 87), Color.rgb(255, 180, 50));
            drawCenterEmoji(canvas, cx, cy + r * 0.24f, r * 0.82f, centerEmoji);
        } else if (MODE_COLLAPSE.equals(mode)) {
            drawWarningShield(canvas, cx, cy, r * 1.02f, Color.rgb(210, 30, 45), Color.rgb(255, 120, 40));
            drawFallingRocks(canvas, cx, cy, r);
            drawCenterEmoji(canvas, cx, cy + r * 0.22f, r * 0.80f, "\uD83D\uDCA3");
        } else if (MODE_CAMP.equals(mode)) {
            drawSunburst(canvas, cx, cy, r * 1.05f, Color.argb(50, 46, 204, 113));
            drawCampTent(canvas, cx, cy, r * 0.88f);
        } else {
            // MODE_TORCH
            drawSunburst(canvas, cx, cy - r * 0.1f, r * 1.05f, Color.argb(55, 255, 165, 50));
            drawAnimatedTorch(canvas, cx, cy, r * 0.92f);
        }
    }

    private void drawSunburst(Canvas canvas, float cx, float cy, float radius, int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        int rays = 10;
        float angleStep = 360f / rays;
        float offsetDeg = (animPhase * 10f) % 360f;
        canvas.save();
        canvas.rotate(offsetDeg, cx, cy);
        for (int i = 0; i < rays; i++) {
            canvas.save();
            canvas.rotate(i * angleStep, cx, cy);
            path.reset();
            path.moveTo(cx, cy);
            path.lineTo(cx - radius * 0.16f, cy - radius);
            path.lineTo(cx + radius * 0.16f, cy - radius);
            path.close();
            canvas.drawPath(path, paint);
            canvas.restore();
        }
        canvas.restore();
    }

    private void drawSparkles(Canvas canvas, float cx, float cy, float radius, int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        float[] angles = new float[]{0.4f, 1.8f, 3.1f, 4.5f, 5.6f};
        for (int i = 0; i < angles.length; i++) {
            float a = angles[i] + animPhase * 0.15f;
            float sx = cx + (float) Math.cos(a) * radius * (0.85f + (i % 2) * 0.18f);
            float sy = cy + (float) Math.sin(a) * radius * 0.72f;
            float twinkle = 0.5f + 0.5f * (float) Math.sin(animPhase * 2.2f + i * 1.3f);
            float sz = radius * 0.13f * twinkle;
            drawFourPointStar(canvas, sx, sy, sz);
        }
    }

    private void drawFourPointStar(Canvas canvas, float x, float y, float sz) {
        if (sz <= 1f) return;
        path.reset();
        path.moveTo(x, y - sz);
        path.lineTo(x + sz * 0.28f, y - sz * 0.28f);
        path.lineTo(x + sz, y);
        path.lineTo(x + sz * 0.28f, y + sz * 0.28f);
        path.lineTo(x, y + sz);
        path.lineTo(x - sz * 0.28f, y + sz * 0.28f);
        path.lineTo(x - sz, y);
        path.lineTo(x - sz * 0.28f, y - sz * 0.28f);
        path.close();
        canvas.drawPath(path, paint);
    }

    private void drawCrystalDiamond(Canvas canvas, float cx, float cy, float r) {
        float bob = (float) Math.sin(animPhase * 1.6f) * (r * 0.06f);
        cy += bob;

        // Dis koyu golge
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(16, 140, 210));
        path.reset();
        path.moveTo(cx - r * 0.55f, cy - r * 0.45f);
        path.lineTo(cx + r * 0.55f, cy - r * 0.45f);
        path.lineTo(cx + r * 0.92f, cy - r * 0.05f);
        path.lineTo(cx, cy + r * 0.85f);
        path.lineTo(cx - r * 0.92f, cy - r * 0.05f);
        path.close();
        canvas.drawPath(path, paint);

        // Ust parlak yuzey
        paint.setColor(Color.rgb(95, 228, 255));
        path.reset();
        path.moveTo(cx - r * 0.55f, cy - r * 0.45f);
        path.lineTo(cx + r * 0.55f, cy - r * 0.45f);
        path.lineTo(cx + r * 0.92f, cy - r * 0.05f);
        path.lineTo(cx - r * 0.92f, cy - r * 0.05f);
        path.close();
        canvas.drawPath(path, paint);

        // Orta parlak ucgen
        paint.setColor(Color.rgb(175, 245, 255));
        path.reset();
        path.moveTo(cx - r * 0.36f, cy - r * 0.05f);
        path.lineTo(cx + r * 0.36f, cy - r * 0.05f);
        path.lineTo(cx, cy + r * 0.85f);
        path.close();
        canvas.drawPath(path, paint);

        // Beyaz kontur
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(3f, r * 0.05f));
        paint.setColor(Color.WHITE);
        path.reset();
        path.moveTo(cx - r * 0.55f, cy - r * 0.45f);
        path.lineTo(cx + r * 0.55f, cy - r * 0.45f);
        path.lineTo(cx + r * 0.92f, cy - r * 0.05f);
        path.lineTo(cx, cy + r * 0.85f);
        path.lineTo(cx - r * 0.92f, cy - r * 0.05f);
        path.close();
        canvas.drawPath(path, paint);
    }

    private void drawTreasureChest(Canvas canvas, float cx, float cy, float r) {
        float bob = (float) Math.sin(animPhase * 1.8f) * (r * 0.05f);
        cy += bob;

        // Alt ahsap govde
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(155, 85, 32));
        rect.set(cx - r * 0.82f, cy - r * 0.05f, cx + r * 0.82f, cy + r * 0.62f);
        canvas.drawRoundRect(rect, r * 0.14f, r * 0.14f, paint);

        // Parlayan altin yigini (kapak araligindan tasan)
        paint.setColor(Color.rgb(255, 215, 64));
        canvas.drawCircle(cx - r * 0.42f, cy - r * 0.06f, r * 0.22f, paint);
        canvas.drawCircle(cx, cy - r * 0.14f, r * 0.26f, paint);
        canvas.drawCircle(cx + r * 0.42f, cy - r * 0.06f, r * 0.22f, paint);

        // Ust acik kapak
        paint.setColor(Color.rgb(190, 108, 42));
        rect.set(cx - r * 0.84f, cy - r * 0.62f, cx + r * 0.84f, cy - r * 0.12f);
        canvas.drawRoundRect(rect, r * 0.22f, r * 0.22f, paint);

        // Altin seritler & kilit
        paint.setColor(Color.rgb(255, 201, 60));
        rect.set(cx - r * 0.84f, cy - r * 0.10f, cx + r * 0.84f, cy + r * 0.06f);
        canvas.drawRect(rect, paint);

        rect.set(cx - r * 0.18f, cy - r * 0.15f, cx + r * 0.18f, cy + r * 0.24f);
        canvas.drawRoundRect(rect, r * 0.08f, r * 0.08f, paint);

        // Kontur
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(3f, r * 0.045f));
        paint.setColor(Color.rgb(255, 232, 130));
        rect.set(cx - r * 0.82f, cy - r * 0.05f, cx + r * 0.82f, cy + r * 0.62f);
        canvas.drawRoundRect(rect, r * 0.14f, r * 0.14f, paint);
    }

    private void drawWarningShield(Canvas canvas, float cx, float cy, float r, int fillColor, int borderColor) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fillColor);
        canvas.drawCircle(cx, cy, r * 0.88f, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(5f, r * 0.09f));
        paint.setColor(borderColor);
        canvas.drawCircle(cx, cy, r * 0.88f, paint);
    }

    private void drawFallingRocks(Canvas canvas, float cx, float cy, float r) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(120, 125, 145));
        for (int i = 0; i < 6; i++) {
            float angle = i * 1.05f + animPhase * 0.4f;
            float dist = r * (0.95f + 0.18f * (float) Math.sin(animPhase * 2f + i));
            float rx = cx + (float) Math.cos(angle) * dist;
            float ry = cy + (float) Math.sin(angle) * dist * 0.7f;
            canvas.drawCircle(rx, ry, r * 0.14f, paint);
        }
    }

    private void drawCampTent(Canvas canvas, float cx, float cy, float r) {
        // Cimen zemini
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(46, 204, 113));
        rect.set(cx - r * 1.0f, cy + r * 0.48f, cx + r * 1.0f, cy + r * 0.72f);
        canvas.drawRoundRect(rect, r * 0.2f, r * 0.2f, paint);

        // Turuncu cadir
        paint.setColor(Color.rgb(255, 140, 66));
        path.reset();
        path.moveTo(cx, cy - r * 0.62f);
        path.lineTo(cx + r * 0.85f, cy + r * 0.56f);
        path.lineTo(cx - r * 0.85f, cy + r * 0.56f);
        path.close();
        canvas.drawPath(path, paint);

        // Cadir kapisi
        paint.setColor(Color.rgb(45, 32, 68));
        path.reset();
        path.moveTo(cx, cy - r * 0.05f);
        path.lineTo(cx + r * 0.30f, cy + r * 0.56f);
        path.lineTo(cx - r * 0.30f, cy + r * 0.56f);
        path.close();
        canvas.drawPath(path, paint);
    }

    private void drawAnimatedTorch(Canvas canvas, float cx, float cy, float r) {
        float flicker = 1f + 0.10f * (float) Math.sin(animPhase * 3.1f);
        float sway = (float) Math.sin(animPhase * 2.2f) * r * 0.07f;

        // Ahsap sap
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(142, 86, 46));
        path.reset();
        path.moveTo(cx - r * 0.18f, cy + r * 0.05f);
        path.lineTo(cx + r * 0.18f, cy + r * 0.05f);
        path.lineTo(cx + r * 0.11f, cy + r * 0.82f);
        path.lineTo(cx - r * 0.11f, cy + r * 0.82f);
        path.close();
        canvas.drawPath(path, paint);

        // Metal halka
        paint.setColor(Color.rgb(180, 190, 210));
        rect.set(cx - r * 0.25f, cy - r * 0.06f, cx + r * 0.25f, cy + r * 0.10f);
        canvas.drawRoundRect(rect, r * 0.06f, r * 0.06f, paint);

        // Dis turuncu alev
        paint.setColor(Color.rgb(255, 110, 35));
        path.reset();
        path.moveTo(cx - r * 0.32f, cy - r * 0.04f);
        path.quadTo(cx - r * 0.38f, cy - r * 0.52f * flicker, cx + sway, cy - r * 0.90f * flicker);
        path.quadTo(cx + r * 0.38f, cy - r * 0.52f * flicker, cx + r * 0.32f, cy - r * 0.04f);
        path.close();
        canvas.drawPath(path, paint);

        // Ic sari alev
        paint.setColor(Color.rgb(255, 224, 70));
        path.reset();
        path.moveTo(cx - r * 0.18f, cy - r * 0.06f);
        path.quadTo(cx - r * 0.20f, cy - r * 0.36f * flicker, cx + sway * 0.6f, cy - r * 0.60f * flicker);
        path.quadTo(cx + r * 0.20f, cy - r * 0.36f * flicker, cx + r * 0.18f, cy - r * 0.06f);
        path.close();
        canvas.drawPath(path, paint);
    }

    private void drawCenterEmoji(Canvas canvas, float cx, float cy, float size, String emoji) {
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(size);
        canvas.drawText(emoji, cx, cy, textPaint);
    }

    private void drawValuePill(Canvas canvas, float cx, float cy, String text, int bgColor, int fgColor) {
        textPaint.setTextSize(Math.max(24f, getHeight() * 0.14f));
        float tw = textPaint.measureText(text);
        float padX = 24f;
        float padY = 12f;
        rect.set(cx - tw / 2f - padX, cy - textPaint.getTextSize() * 0.72f - padY,
                cx + tw / 2f + padX, cy + padY * 1.1f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(bgColor);
        canvas.drawRoundRect(rect, 22f, 22f, paint);

        textPaint.setColor(fgColor);
        canvas.drawText(text, cx, cy, textPaint);
    }
}

package com.madenciler.oyun;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Ekranin uzerinde elmas patlamasi, konfeti yagmuru, dusen kayalar ve
 * yukari suzulen dev tezahurat emojileri cizen hafif parcacik katmani.
 * Bosken sifir CPU kullanir (E-Tab 5 dostu).
 */
public class ParticleOverlayView extends View {

    private static class Particle {
        float x, y, vx, vy, gravity, size, alpha, decay;
        int color;
        String text; // null ise renkli daire/konfeti, doluysa ucan emoji/yazi
    }

    private final List<Particle> particles = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();
    private boolean running = false;

    private final Runnable frameRunnable = new Runnable() {
        @Override
        public void run() {
            if (particles.isEmpty()) {
                running = false;
                invalidate();
                return;
            }
            Iterator<Particle> it = particles.iterator();
            while (it.hasNext()) {
                Particle p = it.next();
                p.x += p.vx;
                p.y += p.vy;
                p.vy += p.gravity;
                p.alpha -= p.decay;
                if (p.alpha <= 0f || p.y > getHeight() + 120f || p.y < -160f) {
                    it.remove();
                }
            }
            invalidate();
            if (!particles.isEmpty()) {
                postDelayed(this, 25); // ~40 FPS
            } else {
                running = false;
            }
        }
    };

    public ParticleOverlayView(Context context) {
        super(context);
        init();
    }

    public ParticleOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ParticleOverlayView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
    }

    public void burstGems(String bonusLabel) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float cx = w * 0.38f;
        float cy = h * 0.42f;
        String[] icons = new String[]{"\uD83D\uDC8E", "\u2B50", "\uD83C\uDF1F"};

        for (int i = 0; i < 18; i++) {
            Particle p = new Particle();
            p.x = cx + (rnd.nextFloat() - 0.5f) * 80f;
            p.y = cy + (rnd.nextFloat() - 0.5f) * 40f;
            p.vx = (rnd.nextFloat() - 0.5f) * 18f;
            p.vy = -8f - rnd.nextFloat() * 14f;
            p.gravity = 0.55f;
            p.size = 34f + rnd.nextFloat() * 20f;
            p.alpha = 255f;
            p.decay = 4.2f;
            p.color = Color.WHITE;
            p.text = icons[i % icons.length];
            particles.add(p);
        }

        if (bonusLabel != null && !bonusLabel.isEmpty()) {
            Particle label = new Particle();
            label.x = cx;
            label.y = cy - 20f;
            label.vx = 0f;
            label.vy = -4.2f;
            label.gravity = 0.02f;
            label.size = 54f;
            label.alpha = 255f;
            label.decay = 3.2f;
            label.color = Color.rgb(255, 224, 90);
            label.text = bonusLabel;
            particles.add(label);
        }
        startLoop();
    }

    public void burstCollapse() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        int[] colors = new int[]{
                Color.rgb(255, 71, 87),
                Color.rgb(255, 140, 66),
                Color.rgb(130, 138, 160),
                Color.rgb(90, 96, 120)
        };
        for (int i = 0; i < 28; i++) {
            Particle p = new Particle();
            p.x = rnd.nextFloat() * w;
            p.y = -20f - rnd.nextFloat() * 120f;
            p.vx = (rnd.nextFloat() - 0.5f) * 6f;
            p.vy = 6f + rnd.nextFloat() * 10f;
            p.gravity = 0.6f;
            p.size = 12f + rnd.nextFloat() * 18f;
            p.alpha = 255f;
            p.decay = 3.5f;
            p.color = colors[i % colors.length];
            p.text = (i % 5 == 0) ? "\uD83D\uDD25" : null;
            particles.add(p);
        }
        startLoop();
    }

    public void burstConfetti() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        int[] colors = new int[]{
                Color.rgb(255, 201, 60),
                Color.rgb(56, 217, 255),
                Color.rgb(46, 204, 113),
                Color.rgb(255, 107, 129),
                Color.rgb(162, 115, 255)
        };
        for (int i = 0; i < 42; i++) {
            Particle p = new Particle();
            p.x = rnd.nextFloat() * w;
            p.y = -20f - rnd.nextFloat() * 180f;
            p.vx = (rnd.nextFloat() - 0.5f) * 5f;
            p.vy = 4f + rnd.nextFloat() * 7f;
            p.gravity = 0.14f;
            p.size = 10f + rnd.nextFloat() * 12f;
            p.alpha = 255f;
            p.decay = 2.0f;
            p.color = colors[i % colors.length];
            p.text = (i % 6 == 0) ? "\u2B50" : null;
            particles.add(p);
        }
        startLoop();
    }

    public void floatReactionEmoji(String emoji) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0 || emoji == null) return;

        for (int i = 0; i < 6; i++) {
            Particle p = new Particle();
            p.x = w * (0.15f + rnd.nextFloat() * 0.70f);
            p.y = h * (0.78f + rnd.nextFloat() * 0.15f);
            p.vx = (rnd.nextFloat() - 0.5f) * 2.8f;
            p.vy = -7f - rnd.nextFloat() * 5f;
            p.gravity = -0.05f;
            p.size = 56f + rnd.nextFloat() * 24f;
            p.alpha = 255f;
            p.decay = 3.2f;
            p.color = Color.WHITE;
            p.text = emoji;
            particles.add(p);
        }
        startLoop();
    }

    private void startLoop() {
        if (!running) {
            running = true;
            removeCallbacks(frameRunnable);
            post(frameRunnable);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        for (Particle p : particles) {
            int a = Math.max(0, Math.min(255, (int) p.alpha));
            if (p.text != null) {
                textPaint.setColor(p.color);
                textPaint.setAlpha(a);
                textPaint.setTextSize(p.size);
                canvas.drawText(p.text, p.x, p.y, textPaint);
            } else {
                paint.setColor(p.color);
                paint.setAlpha(a);
                canvas.drawRect(p.x - p.size / 2f, p.y - p.size / 2f,
                        p.x + p.size / 2f, p.y + p.size / 2f, paint);
            }
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        running = false;
        removeCallbacks(frameRunnable);
        particles.clear();
        super.onDetachedFromWindow();
    }
}

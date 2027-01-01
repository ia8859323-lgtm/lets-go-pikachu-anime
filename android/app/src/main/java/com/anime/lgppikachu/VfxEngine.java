package com.anime.lgppikachu;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 60 FPS native Canvas 2D anime VFX & living atmosphere engine.
 */
public class VfxEngine {
    private static class Particle {
        float x, y, vx, vy, size, life, maxLife, rot, vrot;
        int color, kind; // 0=spark, 1=star, 2=heart, 3=petal, 4=smoke, 5=confetti
    }
    private static class Effect {
        String kind;
        float t, dur, fx, fy, tx, ty;
        int color;
    }

    private final List<Particle> ambient = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final List<Effect> effects = new ArrayList<>();
    private final Random rng = new Random();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rf = new RectF();

    public float flashAlpha = 0f;
    public int flashColor = 0xFFFFFFFF;
    public float dimAlpha = 0f;
    public float shakeTime = 0f;

    public VfxEngine() {
        for (int i = 0; i < 24; i++) {
            Particle pt = new Particle();
            pt.x = rng.nextFloat() * GameData.LOGICAL_W;
            pt.y = rng.nextFloat() * GameData.LOGICAL_H;
            pt.vx = -15f - rng.nextFloat() * 18f;
            pt.vy = 8f + rng.nextFloat() * 14f;
            pt.size = 4f + rng.nextFloat() * 5f;
            pt.rot = rng.nextFloat() * 6.28f;
            pt.vrot = (rng.nextFloat() - 0.5f) * 2.4f;
            pt.color = (i % 3 == 0) ? 0xFFFFE88A : ((i % 3 == 1) ? 0xFFFFF8E6 : 0xFFFFC4D6);
            pt.kind = (i % 5 == 0) ? 0 : 3;
            ambient.add(pt);
        }
    }

    public void flash(int color, float alpha) {
        flashColor = color;
        flashAlpha = Math.min(0.60f, alpha);
    }

    public void shake(float dur) {
        shakeTime = Math.max(shakeTime, dur);
    }

    public void spawnSpeedLines(float dur) {
        Effect e = new Effect();
        e.kind = "speed"; e.dur = dur;
        effects.add(e);
    }

    public void spawnAttack(String fx, float fx0, float fy0, float tx, float ty, int col) {
        Effect e = new Effect();
        e.kind = fx; e.fx = fx0; e.fy = fy0; e.tx = tx; e.ty = ty; e.color = col;
        if ("lightning".equals(fx)) {
            e.dur = 0.72f; dimAlpha = 0.42f; flash(0xFFFFF5A8, 0.42f);
            spawnSparks(tx, ty, 0xFFFFE84D, 0xFFFFFFFF, 24, 240);
        } else if ("flame".equals(fx)) {
            e.dur = 0.80f; dimAlpha = 0.24f;
            spawnSparks(tx, ty, 0xFFFF8C1A, 0xFFFFF08A, 24, 210);
        } else if ("water".equals(fx)) {
            e.dur = 0.74f;
            spawnSparks(tx, ty, 0xFF4FD3FF, 0xFFFFFFFF, 22, 220);
        } else if ("leaf".equals(fx)) {
            e.dur = 0.76f;
            spawnSparks(tx, ty, 0xFF52E06B, 0xFFC9FF8C, 20, 190);
        } else if ("ghost".equals(fx)) {
            e.dur = 0.80f; dimAlpha = 0.44f;
            spawnSparks(tx, ty, 0xFFA770FF, 0xFFE2CCFF, 20, 180);
        } else if ("wind".equals(fx)) {
            e.dur = 0.68f;
            spawnSparks(tx, ty, 0xFFDFF0FF, 0xFFFFFFFF, 16, 200);
        } else if ("orb".equals(fx)) {
            e.dur = 0.70f;
            spawnSparks(tx, ty, col, 0xFFFFFFFF, 18, 195);
        } else if ("slash".equals(fx)) {
            e.dur = 0.56f; flash(0xFFFFFFFF, 0.30f);
            spawnSparks(tx, ty, 0xFFFFFFFF, col, 18, 220);
        } else {
            e.dur = 0.50f;
            spawnSparks(tx, ty, 0xFFFFFFFF, 0xFFFFE899, 14, 185);
        }
        effects.add(e);
    }

    public void spawnHeal(float cx, float cy) {
        for (int i = 0; i < 18; i++) {
            Particle pt = new Particle();
            pt.x = cx + (rng.nextFloat() - 0.5f) * 85f;
            pt.y = cy + (rng.nextFloat() - 0.5f) * 35f;
            pt.vx = (rng.nextFloat() - 0.5f) * 38f;
            pt.vy = -58f - rng.nextFloat() * 75f;
            pt.size = 7f + rng.nextFloat() * 6f;
            pt.maxLife = 0.85f + rng.nextFloat() * 0.4f;
            pt.color = (i % 2 == 0) ? 0xFFFF80B5 : 0xFFFFF080;
            pt.kind = (i % 2 == 0) ? 2 : 1;
            particles.add(pt);
        }
    }

    public void spawnDust(float x, float y) {
        if (particles.size() > 140) return;
        Particle pt = new Particle();
        pt.x = x + (rng.nextFloat() - 0.5f) * 14f;
        pt.y = y + (rng.nextFloat() - 0.5f) * 6f;
        pt.vx = (rng.nextFloat() - 0.5f) * 28f;
        pt.vy = -12f - rng.nextFloat() * 22f;
        pt.size = 5f + rng.nextFloat() * 5f;
        pt.maxLife = 0.42f;
        pt.color = 0xFFEAE2C8;
        pt.kind = 4;
        particles.add(pt);
    }

    public void spawnSmoke(float x, float y) {
        if (particles.size() > 140) return;
        Particle pt = new Particle();
        pt.x = x; pt.y = y;
        pt.vx = 12f + rng.nextFloat() * 8f;
        pt.vy = -22f - rng.nextFloat() * 10f;
        pt.size = 9f + rng.nextFloat() * 5f;
        pt.maxLife = 2.4f;
        pt.color = 0xFFFBF8F0;
        pt.kind = 4;
        particles.add(pt);
    }

    public void spawnCatchBurst(float x, float y, boolean ok) {
        spawnSparks(x, y, ok ? 0xFFFFE14D : 0xFFFFFFFF, ok ? 0xFF67D8FF : 0xFFFF7B7B, ok ? 30 : 16, ok ? 260 : 170);
        if (ok) flash(0xFFFFF7C2, 0.36f);
    }

    public void spawnConfetti() {
        int[] cols = {0xFFFFD426, 0xFFFF4D6A, 0xFF3FA8FF, 0xFF4BE07A, 0xFFFFFFFF, 0xFFB27BFF};
        for (int i = 0; i < 80; i++) {
            Particle pt = new Particle();
            pt.x = rng.nextFloat() * GameData.LOGICAL_W;
            pt.y = -30f - rng.nextFloat() * 260f;
            pt.vx = (rng.nextFloat() - 0.5f) * 90f;
            pt.vy = 115f + rng.nextFloat() * 135f;
            pt.size = 9f + rng.nextFloat() * 6f;
            pt.rot = rng.nextFloat() * 6.28f;
            pt.vrot = (rng.nextFloat() - 0.5f) * 7f;
            pt.color = cols[i % cols.length];
            pt.maxLife = 5.5f;
            pt.kind = 5;
            particles.add(pt);
        }
    }

    public void spawnSparks(float x, float y, int c1, int c2, int count, float speed) {
        for (int i = 0; i < count; i++) {
            float ang = rng.nextFloat() * 6.283f;
            float spd = (0.35f + rng.nextFloat() * 0.85f) * speed;
            Particle pt = new Particle();
            pt.x = x; pt.y = y;
            pt.vx = (float) Math.cos(ang) * spd;
            pt.vy = (float) Math.sin(ang) * spd;
            pt.size = 5f + rng.nextFloat() * 7f;
            pt.maxLife = 0.42f + rng.nextFloat() * 0.34f;
            pt.color = (i % 2 == 0) ? c1 : c2;
            pt.kind = (i % 3 == 0) ? 1 : 0;
            particles.add(pt);
        }
    }

    public void update(float dt) {
        flashAlpha = Math.max(0f, flashAlpha - dt * 1.45f);
        dimAlpha = Math.max(0f, dimAlpha - dt * 0.72f);
        shakeTime = Math.max(0f, shakeTime - dt);

        for (Particle a : ambient) {
            a.x += a.vx * dt;
            a.y += a.vy * dt;
            a.rot += a.vrot * dt;
            if (a.x < -20) a.x = GameData.LOGICAL_W + 20;
            if (a.y > GameData.LOGICAL_H + 20) {
                a.y = -20;
                a.x = rng.nextFloat() * GameData.LOGICAL_W;
            }
        }
        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle pt = particles.get(i);
            pt.life += dt;
            pt.x += pt.vx * dt;
            pt.y += pt.vy * dt;
            if (pt.kind == 4) pt.size += dt * 9f;
            else if (pt.kind == 5) pt.rot += pt.vrot * dt;
            else { pt.vx *= 0.94f; pt.vy *= 0.94f; }
            if (pt.life >= pt.maxLife || pt.y > 770) particles.remove(i);
        }
        for (int i = effects.size() - 1; i >= 0; i--) {
            Effect e = effects.get(i);
            e.t += dt;
            if (e.t >= e.dur) effects.remove(i);
        }
    }

    public void render(Canvas c, float timeSec, boolean route1Sparkles) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        if (route1Sparkles) {
            for (int i = 0; i < 12; i++) {
                float sx = (i < 4 ? 140 + i * 65 : 610 + (i - 4) * 65);
                float sy = (i < 4 ? 625 + (i % 2) * 18 : 600 + (i % 3) * 16);
                int a = (int) ((0.25 + 0.35 * Math.sin(timeSec * 3.1 + i * 1.4)) * 255);
                p.setColor(Color.argb(a, 255, 255, 255));
                float w = 14f + 10f * (float) Math.sin(timeSec * 2.0 + i);
                rf.set(sx - w, sy - 2.5f, sx + w, sy + 2.5f);
                c.drawOval(rf, p);
            }
        }

        if (dimAlpha > 0.01f) {
            p.setColor(Color.argb((int) (dimAlpha * 255), 14, 18, 38));
            c.drawRect(0, 0, GameData.LOGICAL_W, GameData.LOGICAL_H, p);
        }

        for (Particle a : ambient) {
            c.save();
            c.translate(a.x, a.y);
            c.rotate((float) Math.toDegrees(a.rot));
            p.setColor(a.color);
            p.setAlpha(a.kind == 0 ? 180 : 195);
            if (a.kind == 0) {
                c.drawCircle(0, 0, a.size * 0.45f, p);
            } else {
                rf.set(-a.size, -a.size * 0.48f, a.size, a.size * 0.48f);
                c.drawOval(rf, p);
            }
            c.restore();
        }
        p.setAlpha(255);

        for (Effect e : effects) {
            drawEffect(c, e, e.t / e.dur);
        }

        for (Particle pt : particles) {
            float a = Math.max(0f, 1f - pt.life / pt.maxLife);
            c.save();
            c.translate(pt.x, pt.y);
            p.setStyle(Paint.Style.FILL);
            p.setColor(pt.color);
            p.setAlpha((int) (a * (pt.kind == 4 ? 120 : 255)));
            if (pt.kind == 2) {
                float s = pt.size * 0.72f;
                path.reset();
                path.moveTo(0, s * 0.6f);
                path.cubicTo(-s, 0, -s, -s, 0, -s * 0.3f);
                path.cubicTo(s, -s, s, 0, 0, s * 0.6f);
                c.drawPath(path, p);
            } else if (pt.kind == 1) {
                drawStar(c, pt.size, pt.size * 0.38f, 4);
            } else if (pt.kind == 5) {
                c.rotate((float) Math.toDegrees(pt.rot));
                c.drawRect(-pt.size * 0.5f, -pt.size * 0.35f, pt.size * 0.5f, pt.size * 0.35f, p);
            } else {
                c.drawCircle(0, 0, pt.size * (pt.kind == 4 ? 1f : (0.5f + a * 0.5f)), p);
            }
            c.restore();
        }
        p.setAlpha(255);

        if (flashAlpha > 0.01f) {
            p.setColor(flashColor);
            p.setAlpha((int) (flashAlpha * 255));
            c.drawRect(0, 0, GameData.LOGICAL_W, GameData.LOGICAL_H, p);
            p.setAlpha(255);
        }
    }

    private void drawStar(Canvas c, float outerR, float innerR, int spikes) {
        path.reset();
        double rot = -Math.PI / 2;
        double step = Math.PI / spikes;
        for (int i = 0; i < spikes * 2; i++) {
            float rr = (i % 2 == 0) ? outerR : innerR;
            float px = (float) Math.cos(rot) * rr;
            float py = (float) Math.sin(rot) * rr;
            if (i == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
            rot += step;
        }
        path.close();
        c.drawPath(path, p);
    }

    private void drawEffect(Canvas c, Effect e, float pr) {
        p.setShader(null);
        if ("speed".equals(e.kind)) {
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFFFFFFFF);
            p.setAlpha((int) (Math.sin(pr * Math.PI) * 140));
            for (int i = 0; i < 20; i++) {
                float y = (i / 20f) * GameData.LOGICAL_H;
                float x = ((i * 213 + e.t * 2100) % 1500) - 200;
                p.setStrokeWidth(i % 3 == 0 ? 5f : 2.2f);
                c.drawLine(x, y, x + 280, y - 22, p);
            }
            p.setAlpha(255);
        } else if ("lightning".equals(e.kind)) {
            int alpha = (int) (Math.max(0f, 1f - pr * 1.15f) * 255);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            drawBolt(c, e.tx - 24, -20, e.tx, e.ty + 18, 36f, Color.argb((int) (alpha * 0.5f), 255, 224, 51), e.t);
            drawBolt(c, e.tx - 24, -20, e.tx, e.ty + 18, 16f, Color.argb(alpha, 255, 217, 0), e.t);
            drawBolt(c, e.tx - 24, -20, e.tx, e.ty + 18, 6f, Color.argb(alpha, 255, 255, 255), e.t);
            drawBolt(c, e.fx, e.fy - 20, e.tx, e.ty, 10f, Color.argb(alpha, 255, 232, 77), e.t);
            drawBolt(c, e.fx, e.fy - 20, e.tx, e.ty, 4f, Color.argb(alpha, 255, 255, 255), e.t);
            p.setColor(Color.argb(alpha, 255, 232, 77));
            p.setStrokeWidth(8f * (1f - pr));
            float rx = 28 + pr * 155, ry = 14 + pr * 78;
            rf.set(e.tx - rx, e.ty + 20 - ry, e.tx + rx, e.ty + 20 + ry);
            c.drawOval(rf, p);
        } else if ("flame".equals(e.kind)) {
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 12; i++) {
                float fp = (pr - i * 0.035f) / 0.55f;
                if (fp <= 0f || fp >= 1f) continue;
                float x = e.fx + (e.tx - e.fx) * Math.min(1f, fp * 1.1f);
                float y = e.fy + (e.ty - e.fy) * Math.min(1f, fp * 1.1f) + (float) Math.sin(i * 3 + e.t * 16) * 18f;
                float r = (22f + fp * 52f) * (1f - fp * 0.35f);
                p.setColor(fp < 0.35f ? 0xFFFFF3A3 : (fp < 0.65f ? 0xFFFF9421 : 0xFFE83317));
                p.setAlpha((int) ((1f - fp) * 235));
                c.drawCircle(x, y, r, p);
            }
            p.setAlpha(255);
        } else if ("water".equals(e.kind)) {
            float ex = e.fx + (e.tx - e.fx) * Math.min(1f, pr * 1.8f);
            float ey = e.fy + (e.ty - e.fy) * Math.min(1f, pr * 1.8f);
            int a = (int) (Math.max(0f, 1f - Math.max(0f, pr - 0.5f) * 2f) * 235);
            path.reset();
            path.moveTo(e.fx, e.fy);
            path.quadTo((e.fx + ex) / 2f, Math.min(e.fy, ey) - 48f, ex, ey);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(Color.argb((int) (a * 0.72f), 30, 148, 255));
            p.setStrokeWidth(40f);
            c.drawPath(path, p);
            p.setColor(Color.argb(a, 168, 232, 255));
            p.setStrokeWidth(16f);
            c.drawPath(path, p);
        } else if ("leaf".equals(e.kind)) {
            for (int i = 0; i < 10; i++) {
                float lp = Math.max(0f, Math.min(1f, (pr - i * 0.03f) / 0.6f));
                if (lp <= 0f || lp >= 1f) continue;
                float lx = e.fx + (e.tx - e.fx) * lp;
                float ly = e.fy + (e.ty - e.fy) * lp + (float) Math.sin(lp * Math.PI * 3 + i) * 32f;
                c.save();
                c.translate(lx, ly);
                c.rotate((e.t * 15f + i) * 57f);
                p.setStyle(Paint.Style.FILL);
                p.setColor(i % 2 == 0 ? 0xFF4AD66D : 0xFFA9F266);
                rf.set(-22, -9, 22, 9);
                c.drawOval(rf, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.2f);
                p.setColor(0xFF185E2B);
                c.drawOval(rf, p);
                c.restore();
            }
        } else if ("ghost".equals(e.kind)) {
            float gp = Math.min(1f, pr * 1.4f);
            float ox = e.fx + (e.tx - e.fx) * gp;
            float oy = e.fy + (e.ty - e.fy) * gp;
            float rad = 28f + (float) Math.sin(pr * Math.PI) * 50f;
            p.setStyle(Paint.Style.FILL);
            p.setShader(new RadialGradient(ox, oy, rad * 1.3f,
                new int[]{0xFFFFFFFF, 0xFF9F62FF, 0xFF3E157A, 0x001E0046},
                new float[]{0f, 0.35f, 0.72f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(ox, oy, rad * 1.3f, p);
            p.setShader(null);
        } else if ("wind".equals(e.kind)) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(8f);
            for (int i = 0; i < 4; i++) {
                float wp = (pr - i * 0.08f) / 0.55f;
                if (wp <= 0f || wp >= 1f) continue;
                float wx = e.fx + (e.tx - e.fx) * wp;
                float wy = e.fy + (e.ty - e.fy) * wp + (i - 1.5f) * 24f;
                p.setColor(Color.argb((int) (Math.sin(wp * Math.PI) * 220), 255, 255, 255));
                rf.set(wx - 45, wy - 45, wx + 45, wy + 45);
                c.drawArc(rf, -40, 95, false, p);
            }
        } else if ("orb".equals(e.kind)) {
            float op = Math.min(1f, pr * 1.35f);
            float ox = e.fx + (e.tx - e.fx) * op;
            float oy = e.fy + (e.ty - e.fy) * op - (float) Math.sin(op * Math.PI) * 65f;
            p.setStyle(Paint.Style.FILL);
            p.setShader(new RadialGradient(ox, oy, 46f,
                new int[]{0xFFFFFFFF, e.color, 0x00FFFFFF},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(ox, oy, 46f, p);
            p.setShader(null);
        } else if ("slash".equals(e.kind)) {
            float a = 1f - pr;
            c.save();
            c.translate(e.tx, e.ty);
            c.rotate(-36f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            float rad = 98f + pr * 34f;
            rf.set(-rad, -rad, rad, rad);
            p.setColor(e.color); p.setAlpha((int) (a * 255)); p.setStrokeWidth(22f * a);
            c.drawArc(rf, -62, 124, false, p);
            p.setColor(0xFFFFFFFF); p.setAlpha((int) (a * 255)); p.setStrokeWidth(8f * a);
            c.drawArc(rf, -62, 124, false, p);
            c.restore();
        } else {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFFFFF);
            p.setAlpha((int) ((1f - pr) * 255));
            c.save();
            c.translate(e.tx, e.ty);
            drawStar(c, 28f + pr * 88f, 12f + pr * 22f, 8);
            c.restore();
            p.setAlpha(255);
        }
    }

    private void drawBolt(Canvas c, float x0, float y0, float x1, float y1, float w, int col, float t) {
        p.setColor(col);
        p.setStrokeWidth(w);
        path.reset();
        path.moveTo(x0, y0);
        for (int i = 1; i < 9; i++) {
            float f = i / 9f;
            float j = (float) Math.sin(i * 7.3 + t * 42) * 32f;
            path.lineTo(x0 + (x1 - x0) * f + j, y0 + (y1 - y0) * f);
        }
        path.lineTo(x1, y1);
        c.drawPath(path, p);
    }
}

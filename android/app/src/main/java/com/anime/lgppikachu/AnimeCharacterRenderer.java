package com.anime.lgppikachu;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * Crisp cel-shaded 2D Anime character & prop renderer (zero pixel art).
 * Supports true 4-directional GBA-style walking animations (UP/DOWN/LEFT/RIGHT),
 * leg stride, arm swing, backpack rear view, hair tufts, eye blinks, and expressive roles.
 */
public class AnimeCharacterRenderer {
    public static final int DIR_DOWN = 0;
    public static final int DIR_UP = 1;
    public static final int DIR_LEFT = 2;
    public static final int DIR_RIGHT = 3;

    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rf = new RectF();

    public AnimeCharacterRenderer() {
        pFill.setStyle(Paint.Style.FILL);
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setStrokeJoin(Paint.Join.ROUND);
        pStroke.setStrokeCap(Paint.Cap.ROUND);
        pStroke.setColor(0xFF1D1926);
        pGlow.setStyle(Paint.Style.FILL);
    }

    public void drawCharacter(Canvas c, String role, float cx, float footY, float scale,
                              int dir, float walkPhase, boolean walking, float timeSec) {
        c.save();
        c.translate(cx, footY);
        float bob = walking ? -Math.abs((float) Math.sin(walkPhase * 2f)) * 7f * scale : (float) Math.sin(timeSec * 2.4f) * 1.8f * scale;
        float stride = walking ? (float) Math.sin(walkPhase) * 11f * scale : 0f;
        float swing = walking ? (float) Math.sin(walkPhase) * 10f * scale : 0f;

        // Ground contact shadow (squashes subtly as character hops during walk)
        float shScale = walking ? 0.90f + 0.12f * (float) Math.cos(walkPhase * 2f) : 1f;
        pFill.setShader(null);
        pFill.setColor(0x55122618);
        rf.set(-24f * scale * shScale, -7f * scale, 24f * scale * shScale, 7f * scale);
        c.drawOval(rf, pFill);

        if (dir == DIR_LEFT) c.scale(-1f, 1f);
        boolean side = (dir == DIR_LEFT || dir == DIR_RIGHT);
        boolean back = (dir == DIR_UP);

        c.translate(0, bob);
        c.scale(scale, scale);

        // Role palette
        int jacket = 0xFF216EE0, jacketHi = 0xFF4CA0FF, pants = 0xFF2D3C54, shoes = 0xFFEE363E;
        int hair = 0xFF1F2430, capCol = 0xFFEE3038, skin = 0xFFFFD9B8;
        boolean hasCap = false, hasBackpack = false, labCoat = false, nurse = false, badgeAlert = false;
        switch (role) {
            case "hero":
                jacket = 0xFF1F6CE0; jacketHi = 0xFF53A3FF; hasCap = true; hasBackpack = true;
                break;
            case "rival":
                jacket = 0xFF4A2EA8; jacketHi = 0xFF7B5DF0; hair = 0xFF753B24; shoes = 0xFF39425C; pants = 0xFF2C2942;
                break;
            case "oak":
                jacket = 0xFFF2F5FA; jacketHi = 0xFFFFFFFF; hair = 0xFF8C929E; pants = 0xFF6B533E; shoes = 0xFF4A3525; labCoat = true;
                break;
            case "mom":
                jacket = 0xFFE86A8C; jacketHi = 0xFFFF9DB7; hair = 0xFF6E3B25; pants = 0xFF3E65A3; shoes = 0xFF8F4E2E;
                break;
            case "nurse":
                jacket = 0xFFFFB2C8; jacketHi = 0xFFFFDBE6; hair = 0xFFF06E96; pants = 0xFFFFFFFF; shoes = 0xFFD94A76; nurse = true;
                break;
            case "mart":
                jacket = 0xFF1F9E7A; jacketHi = 0xFF4CD1AB; hair = 0xFF2A3B4C; hasCap = true; capCol = 0xFF1C87CC;
                break;
            case "rohan":
                jacket = 0xFFF09A1F; jacketHi = 0xFFFFC95E; hair = 0xFF3B281E; pants = 0xFF2B4C7E; hasCap = true; capCol = 0xFF1F9E50;
                break;
            case "aarav":
                jacket = 0xFF2F944A; jacketHi = 0xFF62C97D; hair = 0xFF2B331E; pants = 0xFF4F4329; hasCap = true; capCol = 0xFF6B8E23;
                break;
            case "vikram":
                jacket = 0xFFD93040; jacketHi = 0xFFFF6E75; hair = 0xFF1C1D2E; pants = 0xFF202A3D; shoes = 0xFF9C1622;
                break;
        }

        // Backpack drawn behind when facing front/side, or on top when facing UP!
        if (hasBackpack && !back) {
            pFill.setColor(0xFFF2B824);
            rf.set(side ? -22 : -18, -50, side ? -4 : 18, -22);
            c.drawRoundRect(rf, 8, 8, pFill);
            pStroke.setStrokeWidth(2.8f);
            c.drawRoundRect(rf, 8, 8, pStroke);
        }

        // Legs with crisp alternating stride
        drawLeg(c, side ? 0 : -8.5f, -21, side ? stride * 0.7f : stride * 0.85f, pants, shoes, side);
        drawLeg(c, side ? 0 : 8.5f, -21, side ? -stride * 0.7f : -stride * 0.85f, pants, shoes, side);

        // Arms (rear arm first for side view)
        if (!side) {
            drawArm(c, -18, -46, -swing * 0.7f, jacket, skin, false);
            drawArm(c, 18, -46, swing * 0.7f, jacket, skin, role.equals("hero") || role.equals("rival"));
        } else {
            drawArm(c, 2, -45, -swing * 0.7f, jacket, skin, role.equals("hero"));
        }

        // Torso (cel-shaded gradient!)
        float tw = side ? 13f : 18.5f;
        pFill.setShader(new LinearGradient(-tw, -50, tw, -18, jacketHi, jacket, Shader.TileMode.CLAMP));
        rf.set(-tw, -50, tw, -18);
        c.drawRoundRect(rf, 9, 9, pFill);
        pFill.setShader(null);
        if (labCoat) {
            pFill.setColor(0xFFDCE5F2);
            rf.set(-tw, -30, tw, -14);
            c.drawRoundRect(rf, 5, 5, pFill);
            pFill.setColor(0xFF3E638F);
            rf.set(-4, -49, 4, -30);
            c.drawRect(rf, pFill);
        } else if (!back && !side) {
            // Iconic anime white collar & center zipper stripe
            pFill.setColor(0xFFFFFFFF);
            rf.set(-5, -49, 5, -20);
            c.drawRect(rf, pFill);
            pFill.setColor(role.equals("rival") ? 0xFFF5C042 : (role.equals("vikram") ? 0xFFFFD84D : 0xFF1F2430));
            rf.set(-2.5f, -49, 2.5f, -20);
            c.drawRect(rf, pFill);
        }
        pStroke.setStrokeWidth(3.0f);
        rf.set(-tw, -50, tw, -18);
        c.drawRoundRect(rf, 9, 9, pStroke);

        // Backpack drawn on TOP when facing UP!
        if (hasBackpack && back) {
            pFill.setColor(0xFFF2B824);
            rf.set(-16, -48, 16, -21);
            c.drawRoundRect(rf, 8, 8, pFill);
            pFill.setColor(0xFFFFDE6B);
            rf.set(-13, -44, 13, -36);
            c.drawRoundRect(rf, 4, 4, pFill);
            pStroke.setStrokeWidth(2.8f);
            rf.set(-16, -48, 16, -21);
            c.drawRoundRect(rf, 8, 8, pStroke);
        }

        // Head (large expressive anime proportions!)
        float hy = -68f;
        pFill.setColor(skin);
        c.drawCircle(0, hy, 18.5f, pFill);
        pStroke.setStrokeWidth(3.2f);
        c.drawCircle(0, hy, 18.5f, pStroke);

        // Hair base & iconic anime spikes
        if (back) {
            pFill.setColor(hair);
            c.drawCircle(0, hy - 2, 19.2f, pFill);
            pStroke.setStrokeWidth(3.0f);
            c.drawCircle(0, hy - 2, 19.2f, pStroke);
        } else {
            // Side spiky hair tufts
            path.reset();
            path.moveTo(-18, hy - 4);
            path.lineTo(-24, hy + 4);
            path.lineTo(-15, hy + 6);
            if (!side) {
                path.moveTo(18, hy - 4);
                path.lineTo(24, hy + 4);
                path.lineTo(15, hy + 6);
            }
            pFill.setColor(hair);
            c.drawPath(path, pFill);
            pStroke.setStrokeWidth(2.4f);
            c.drawPath(path, pStroke);

            if (!hasCap && !nurse) {
                // Expressive spiky hair crown
                path.reset();
                path.moveTo(-18, hy - 3);
                path.lineTo(-21, hy - 14);
                path.lineTo(-10, hy - 12);
                path.lineTo(-6, hy - 24);
                path.lineTo(2, hy - 15);
                path.lineTo(11, hy - 24);
                path.lineTo(14, hy - 12);
                path.lineTo(22, hy - 11);
                path.lineTo(18, hy - 1);
                path.quadTo(0, hy - 14, -18, hy - 3);
                path.close();
                pFill.setColor(hair);
                c.drawPath(path, pFill);
                pStroke.setStrokeWidth(2.8f);
                c.drawPath(path, pStroke);
            }
        }

        // Expressive anime eyes & blink
        if (!back) {
            boolean blink = (timeSec % 4.3f) > 4.18f;
            float ex1 = side ? 6f : -6.5f;
            float ex2 = side ? 13.5f : 6.5f;
            if (blink) {
                pStroke.setStrokeWidth(2.2f);
                c.drawLine(ex1 - 3, hy + 2, ex1 + 3, hy + 2, pStroke);
                if (!side) c.drawLine(ex2 - 3, hy + 2, ex2 + 3, hy + 2, pStroke);
            } else {
                pFill.setColor(0xFF1A1E2B);
                rf.set(ex1 - 3.2f, hy - 2.5f, ex1 + 3.2f, hy + 6.5f);
                c.drawOval(rf, pFill);
                pFill.setColor(0xFFFFFFFF);
                c.drawCircle(ex1 + 1.0f, hy - 0.5f, 1.4f, pFill);
                if (!side) {
                    pFill.setColor(0xFF1A1E2B);
                    rf.set(ex2 - 3.2f, hy - 2.5f, ex2 + 3.2f, hy + 6.5f);
                    c.drawOval(rf, pFill);
                    pFill.setColor(0xFFFFFFFF);
                    c.drawCircle(ex2 + 1.0f, hy - 0.5f, 1.4f, pFill);
                }
            }
            // Smile
            pStroke.setStrokeWidth(2.2f);
            pStroke.setColor(0xFF6B3220);
            if (side) {
                c.drawArc(new RectF(5, hy + 6, 15, hy + 13), 10, 110, false, pStroke);
            } else {
                c.drawArc(new RectF(-5, hy + 7, 5, hy + 14), 15, 150, false, pStroke);
            }
            pStroke.setColor(0xFF1D1926);
        }

        // Iconic Red & White Anime Cap or Nurse Hat
        if (hasCap) {
            pFill.setColor(capCol);
            rf.set(-19.5f, hy - 23, 19.5f, hy - 2);
            c.drawArc(rf, 180, 180, true, pFill);
            if (!back && !side) {
                pFill.setColor(0xFFFFFFFF);
                rf.set(-10, hy - 21, 10, hy - 6);
                c.drawArc(rf, 180, 180, true, pFill);
                // Emblem mark
                pFill.setColor(0xFF1E73E8);
                c.drawCircle(0, hy - 12, 3.3f, pFill);
            }
            pStroke.setStrokeWidth(3.0f);
            rf.set(-19.5f, hy - 23, 19.5f, hy - 2);
            c.drawArc(rf, 180, 180, true, pStroke);
            // Brim
            pFill.setColor(Color.rgb(
                Math.max(0, Color.red(capCol) - 18),
                Math.max(0, Color.green(capCol) - 18),
                Math.max(0, Color.blue(capCol) - 18)));
            if (side) {
                rf.set(-2, hy - 8, 25, hy - 1);
            } else if (back) {
                rf.set(-15, hy - 8, 15, hy - 2);
            } else {
                rf.set(-18, hy - 7, 18, hy);
            }
            c.drawRoundRect(rf, 4, 4, pFill);
            pStroke.setStrokeWidth(2.6f);
            c.drawRoundRect(rf, 4, 4, pStroke);
        } else if (nurse) {
            pFill.setColor(0xFFFF6E9A);
            c.drawCircle(0, hy - 6, 20, pFill);
            pStroke.setStrokeWidth(2.8f);
            c.drawCircle(0, hy - 6, 20, pStroke);
            pFill.setColor(0xFFFFFFFF);
            rf.set(-10, hy - 27, 10, hy - 13);
            c.drawRoundRect(rf, 4, 4, pFill);
            pStroke.setStrokeWidth(2.4f);
            c.drawRoundRect(rf, 4, 4, pStroke);
            pFill.setColor(0xFFEE363E);
            c.drawRect(-2, hy - 24, 2, hy - 16, pFill);
            c.drawRect(-4, hy - 21.5f, 4, hy - 18.5f, pFill);
        }

        c.restore();
    }

    private void drawLeg(Canvas c, float x, float y, float swingY, int pants, int shoes, boolean side) {
        pFill.setColor(pants);
        rf.set(x - 5.2f, y, x + 5.2f, y + 17 + swingY * 0.4f);
        c.drawRoundRect(rf, 4, 4, pFill);
        pStroke.setStrokeWidth(2.6f);
        c.drawRoundRect(rf, 4, 4, pStroke);
        // Sneaker
        pFill.setColor(shoes);
        rf.set(x - 6.5f, y + 12 + swingY * 0.4f, x + (side ? 9.5f : 6.5f), y + 21 + swingY * 0.4f);
        c.drawRoundRect(rf, 4.5f, 4.5f, pFill);
        c.drawRoundRect(rf, 4.5f, 4.5f, pStroke);
    }

    private void drawArm(Canvas c, float x, float y, float swingY, int sleeve, int skin, boolean holdsBall) {
        pStroke.setStrokeWidth(10.5f);
        pStroke.setColor(0xFF1D1926);
        c.drawLine(x, y, x + (x < 0 ? -2 : 2), y + 20 + swingY, pStroke);
        pStroke.setStrokeWidth(6.2f);
        pStroke.setColor(sleeve);
        c.drawLine(x, y, x + (x < 0 ? -2 : 2), y + 20 + swingY, pStroke);
        pStroke.setColor(0xFF1D1926);
        pFill.setColor(skin);
        float hx = x + (x < 0 ? -2 : 2), hy = y + 22 + swingY;
        c.drawCircle(hx, hy, 4.5f, pFill);
        pStroke.setStrokeWidth(2.2f);
        c.drawCircle(hx, hy, 4.5f, pStroke);
        if (holdsBall) {
            drawPokeball(c, hx + 3, hy + 2, 5.5f, false);
        }
    }

    public void drawPokeball(Canvas c, float cx, float cy, float r, boolean great) {
        pFill.setShader(null);
        // Bottom half white
        pFill.setColor(0xFFF6F9FC);
        c.drawCircle(cx, cy, r, pFill);
        // Top half red or blue
        pFill.setColor(great ? 0xFF1E73E8 : 0xFFEE3038);
        rf.set(cx - r, cy - r, cx + r, cy + r);
        c.drawArc(rf, 180, 180, true, pFill);
        if (great) {
            pFill.setColor(0xFFEE3038);
            c.drawCircle(cx - r * 0.55f, cy - r * 0.35f, r * 0.24f, pFill);
            c.drawCircle(cx + r * 0.55f, cy - r * 0.35f, r * 0.24f, pFill);
        }
        // Center seam
        pStroke.setColor(0xFF1D1926);
        pStroke.setStrokeWidth(Math.max(1.5f, r * 0.14f));
        c.drawLine(cx - r, cy, cx + r, cy, pStroke);
        c.drawCircle(cx, cy, r, pStroke);
        // Gloss button
        pFill.setColor(0xFFFFFFFF);
        c.drawCircle(cx, cy, r * 0.32f, pFill);
        c.drawCircle(cx, cy, r * 0.32f, pStroke);
        pFill.setColor(0x88FFFFFF);
        c.drawCircle(cx - r * 0.34f, cy - r * 0.42f, r * 0.19f, pFill);
    }

    public void drawBadge(Canvas c, float cx, float cy, float r, boolean earned) {
        path.reset();
        for (int i = 0; i < 10; i++) {
            double ang = -Math.PI / 2 + i * Math.PI / 5;
            float rr = (i % 2 == 0) ? r : r * 0.48f;
            float px = cx + (float) Math.cos(ang) * rr;
            float py = cy + (float) Math.sin(ang) * rr;
            if (i == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
        }
        path.close();
        pFill.setColor(earned ? 0xFFFFD12E : 0x66475569);
        c.drawPath(path, pFill);
        pStroke.setColor(earned ? 0xFF5A3900 : 0x88CBD5E1);
        pStroke.setStrokeWidth(Math.max(2f, r * 0.12f));
        c.drawPath(path, pStroke);
        pStroke.setColor(0xFF1D1926);
    }

    public void drawFloatingPrompt(Canvas c, float cx, float cy, String text, int bgColor, int fgColor) {
        Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        pt.setTextSize(17f);
        pt.setFakeBoldText(true);
        float tw = pt.measureText(text);
        float pw = tw + 24f, ph = 28f;
        rf.set(cx - pw / 2f, cy - ph / 2f, cx + pw / 2f, cy + ph / 2f);
        pFill.setColor(bgColor);
        c.drawRoundRect(rf, 14f, 14f, pFill);
        pStroke.setColor(0xFFFFFFFF);
        pStroke.setStrokeWidth(2.4f);
        c.drawRoundRect(rf, 14f, 14f, pStroke);
        pStroke.setColor(0xFF1D1926);
        pt.setColor(fgColor);
        pt.setTextAlign(Paint.Align.CENTER);
        c.drawText(text, cx, cy + 6f, pt);
    }
}

package dev.streammoney;

import net.minecraft.client.gui.GuiGraphics;

/** Effects. Positions depend only on the age in seconds, so they stay smooth at any frame rate. */
final class Fx {
    private static final int[] PARTY = {Draw.GOLD, Draw.CYAN, 0xFFFF6B9A, Draw.GREEN, Draw.PURPLE, Draw.ORANGE};

    private static float rnd(int seed, int i, int k) {
        int h = seed * 73856093 ^ i * 19349663 ^ k * 83492791;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535f;
    }

    private static void piece(GuiGraphics g, float x, float y, float angle, float flip, int w, int h, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().rotate(angle);
        g.pose().scale(1, flip);
        g.fill(-w, -h, w, h, color);
        g.pose().popMatrix();
    }

    /** Confetti falling from the top of an area. */
    static void rain(GuiGraphics g, int seed, int count, float age, int width, int height, float fade) {
        for (int i = 0; i < count; i++) {
            float t = age - rnd(seed, i, 0) * 1.6f;
            if (t < 0) continue;
            float y = -8 + t * (45 + rnd(seed, i, 1) * 55) + t * t * 12;
            if (y > height) continue;
            float x = rnd(seed, i, 2) * width + (float) Math.sin(t * 3 + i) * 7;
            piece(g, x, y, t * (rnd(seed, i, 3) * 8 - 4), (float) Math.cos(t * 7 + i),
                    2, 1, Draw.alpha(PARTY[i % PARTY.length], fade));
        }
    }

    /** Coins thrown out from a point, spinning and falling. */
    static void coins(GuiGraphics g, int seed, int count, float age, float cx, float cy) {
        if (age < 0 || age > 1.8f) return;
        float fade = Draw.clamp((1.8f - age) / 0.6f);
        for (int i = 0; i < count; i++) {
            double a = -Math.PI * (0.1 + 0.8 * rnd(seed, i, 0));
            float v = 60 + rnd(seed, i, 1) * 130;
            float x = cx + (float) Math.cos(a) * v * age;
            float y = cy + (float) Math.sin(a) * v * age + 130 * age * age;
            float spin = Math.abs((float) Math.cos(age * 9 + i));
            g.pose().pushMatrix();
            g.pose().translate(x, y);
            g.pose().scale(0.25f + 0.75f * spin, 1);
            Draw.round(g, -4, -4, 8, 8, 4, Draw.alpha(0xFFB97D10, fade));
            Draw.round(g, -3, -3, 6, 6, 3, Draw.alpha(Draw.GOLD, fade));
            g.fill(-1, -2, 0, 2, Draw.alpha(0xFFFFF3B0, fade));
            g.pose().popMatrix();
        }
    }

    static void firework(GuiGraphics g, int seed, float age, float cx, float cy, int color) {
        if (age < 0 || age > 1.3f) return;
        float fade = Draw.clamp((1.3f - age) / 0.7f);
        for (int i = 0; i < 36; i++) {
            double a = Math.PI * 2 * i / 36 + rnd(seed, i, 0) * 0.15;
            float reach = (30 + rnd(seed, i, 1) * 35);
            for (int k = 0; k < 4; k++) {
                float t = Math.max(0, age - k * 0.04f);
                float d = reach * Draw.easeOut(t / 0.8f);
                float x = cx + (float) Math.cos(a) * d;
                float y = cy + (float) Math.sin(a) * d + 18 * t * t;
                piece(g, x, y, (float) a, 1, k == 0 ? 2 : 1, 1, Draw.alpha(color, fade * (1 - k * 0.24f)));
            }
        }
    }

    /** Slowly turning light rays behind something important. */
    static void rays(GuiGraphics g, float cx, float cy, float radius, float rotation, int color) {
        for (int i = 0; i < 14; i++) {
            g.pose().pushMatrix();
            g.pose().translate(cx, cy);
            g.pose().rotate(rotation + (float) (Math.PI * 2 * i / 14));
            for (int s = 0; s < 8; s++) {
                int x0 = (int) (radius * s / 8), x1 = (int) (radius * (s + 1) / 8);
                int half = Math.max(1, (int) (x1 * 0.09f));
                g.fill(x0, -half, x1, half, Draw.alpha(color, 0.30f * (1 - s / 8f)));
            }
            g.pose().popMatrix();
        }
    }

    /** Countdown ring. fraction is how much is left, 0..1. */
    static void ring(GuiGraphics g, float cx, float cy, int radius, float fraction, int color) {
        int segments = 90;
        for (int i = 0; i < segments; i++) {
            float lit = Draw.clamp(fraction * segments - i);
            g.pose().pushMatrix();
            g.pose().translate(cx, cy);
            g.pose().rotate((float) (Math.PI * 2 * i / segments));
            g.fill(-2, -radius, 1, -radius + 4, Draw.mix(0xFF2C3052, color, lit));
            g.pose().popMatrix();
        }
    }
}

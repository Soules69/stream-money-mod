package dev.streammoney;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

/** Small drawing toolkit: rounded panels, scaled text, easing. */
final class Draw {
    static final int BG = 0xF00E1020, PANEL = 0xFF171A30, PANEL_LIGHT = 0xFF222645;
    static final int WHITE = 0xFFFFFFFF, MUTED = 0xFF9AA0C3, GOLD = 0xFFFFC83D, ORANGE = 0xFFFF8A3D;
    static final int CYAN = 0xFF4DE1FF, GREEN = 0xFF5CF08A, RED = 0xFFFF4D6A, PURPLE = 0xFFB478FF;

    static Font font() { return Minecraft.getInstance().font; }

    /** Multiplies the colour's alpha by f (0..1). */
    static int alpha(int color, float f) {
        int a = (int) ((color >>> 24) * clamp(f));
        return (a << 24) | (color & 0xFFFFFF);
    }

    static int mix(int a, int b, float t) {
        t = clamp(t);
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int x = (a >>> shift) & 0xFF, y = (b >>> shift) & 0xFF;
            out |= Math.round(x + (y - x) * t) << shift;
        }
        return out;
    }

    static float clamp(float t) { return t < 0 ? 0 : t > 1 ? 1 : t; }

    static float easeOut(float t) { t = 1 - clamp(t); return 1 - t * t * t; }

    /** Overshoots a little, then settles. */
    static float easeBack(float t) {
        t = clamp(t) - 1;
        return 1 + 2.7f * t * t * t + 1.7f * t * t;
    }

    static void push(GuiGraphics g, float x, float y, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
    }

    static void pop(GuiGraphics g) { g.pose().popMatrix(); }

    /** Rounded rectangle, drawn at double resolution for smoother corners. */
    static void round(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        if ((color >>> 24) == 0 || w <= 0 || h <= 0) return;
        push(g, x, y, 0.5f);
        int W = w * 2, H = h * 2, R = Math.min(r * 2, Math.min(W, H) / 2);
        g.fill(0, R, W, H - R, color);
        for (int i = 0; i < R; i++) {
            double d = R - i - 0.5;
            int inset = R - (int) Math.round(Math.sqrt(R * R - d * d));
            g.fill(inset, i, W - inset, i + 1, color);
            g.fill(inset, H - 1 - i, W - inset, H - i, color);
        }
        pop(g);
    }

    /** Panel with a 1px coloured border. */
    static void panel(GuiGraphics g, int x, int y, int w, int h, int r, int bg, int border) {
        round(g, x - 1, y - 1, w + 2, h + 2, r + 1, border);
        round(g, x, y, w, h, r, bg);
    }

    static void glow(GuiGraphics g, int x, int y, int w, int h, int r, int color, float strength) {
        for (int i = 6; i >= 1; i--) {
            round(g, x - i, y - i, w + 2 * i, h + 2 * i, r + i, alpha(color, strength * 0.07f));
        }
    }

    static int width(String s, float scale, boolean bold) {
        return (int) Math.ceil(font().width(text(s, bold)) * scale);
    }

    private static Component text(String s, boolean bold) {
        return bold ? Component.literal(s).withStyle(ChatFormatting.BOLD) : Component.literal(s);
    }

    static void str(GuiGraphics g, String s, float x, float y, float scale, int color, boolean bold) {
        if ((color >>> 24) < 8) return;
        push(g, x, y, scale);
        boolean dark = ((color >> 16 & 0xFF) + (color >> 8 & 0xFF) + (color & 0xFF)) < 240;
        g.drawString(font(), text(s, bold), 0, 0, color, !dark);
        pop(g);
    }

    static void str(GuiGraphics g, String s, float x, float y, int color) { str(g, s, x, y, 1, color, false); }

    static void center(GuiGraphics g, String s, float cx, float y, float scale, int color, boolean bold) {
        str(g, s, cx - width(s, scale, bold) / 2f, y, scale, color, bold);
    }

    /** Shortens text with ".." so it fits. */
    static String fit(String s, int max) {
        if (font().width(s) <= max) return s;
        return font().plainSubstrByWidth(s, Math.max(0, max - font().width(".."))) + "..";
    }

    /** Player head if they are in the tab list, otherwise a coloured letter tile. */
    static void head(GuiGraphics g, String player, int x, int y, int size) {
        var connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(player);
        if (info != null) {
            PlayerFaceRenderer.draw(g, info.getSkin(), x, y, size);
            return;
        }
        int[] colors = {0xFFE0567A, 0xFF4F9DDE, 0xFF52B788, 0xFFE09F3E, 0xFF9D6BE0};
        round(g, x, y, size, size, 3, colors[Math.floorMod(player.hashCode(), colors.length)]);
        String letter = player.replace(".", "").isEmpty() ? "?" : player.replace(".", "").substring(0, 1).toUpperCase();
        float s = size / 14f;
        center(g, letter, x + size / 2f, y + size / 2f - 4 * s, s, WHITE, true);
    }
}

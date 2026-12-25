package dev.astra.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class Draw {
    /** Скруглённый прямоугольник (без перекрытия слоёв, чтобы прозрачность не накапливалась). */
    public static void rr(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x + 2, y, x + w - 2, y + 1, c);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, c);
        g.fill(x, y + 2, x + w, y + h - 2, c);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, c);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, c);
    }

    public static void toggle(GuiGraphics g, int x, int y, boolean on, int accent) {
        rr(g, x, y, 28, 14, on ? accent : 0xFF2C2F3A);
        rr(g, on ? x + 16 : x + 2, y + 2, 10, 10, 0xFFFFFFFF);
    }

    public static int lerp(int a, int b, float t) {
        int r = 0;
        for (int sh = 24; sh >= 0; sh -= 8) r |= ((int) (((a >> sh) & 255) + (((b >> sh) & 255) - ((a >> sh) & 255)) * t) & 255) << sh;
        return r;
    }

    public static void toggleAnim(GuiGraphics g, int x, int y, float p, int accent) {
        rr(g, x, y, 28, 14, lerp(0xFF2C2F3A, accent, p));
        rr(g, x + 2 + (int) (14 * p), y + 2, 10, 10, 0xFFFFFFFF);
    }

    public static void text(GuiGraphics g, String s, int x, int y, int c) {
        g.drawString(Minecraft.getInstance().font, s, x, y, c, false);
    }

    public static void center(GuiGraphics g, String s, int cx, int y, int c) {
        var f = Minecraft.getInstance().font;
        g.drawString(f, s, cx - f.width(s) / 2, y, c, false);
    }

    public static int width(String s) { return Minecraft.getInstance().font.width(s); }
    public static boolean in(int mx, int my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
}

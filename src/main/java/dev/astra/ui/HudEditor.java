package dev.astra.ui;

import dev.astra.Config;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;
import java.util.Map;

/** Редактор HUD: элементы перетаскиваются мышью и прилипают к сетке. */
public class HudEditor extends AstraScreen {
    private final Screen parent;
    private String drag;
    private int offX, offY;
    private boolean wasDown;
    private int guideX = -1, guideY = -1, nxs, nys;

    public HudEditor(Screen parent) {
        super("Редактор HUD");
        this.parent = parent;
    }

    @Override
    protected void init() {
        int y = height - 28;
        btn("Сбросить позиции", width / 2 - 105, y, 100, () -> Config.get.pos.clear());
        btn("Готово", width / 2 + 5, y, 100, this::onClose);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0x90000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        boolean snap = dev.astra.Modules.b("interface", "snap");
        int s = Config.grid();
        if (snap) {
            for (int x = 0; x < width; x += s) g.fill(x, 0, x + 1, height, (x / s) % 4 == 0 ? 0x30FFFFFF : 0x12FFFFFF);
            for (int y = 0; y < height; y += s) g.fill(0, y, width, y + 1, (y / s) % 4 == 0 ? 0x30FFFFFF : 0x12FFFFFF);
        }
        boolean down = GLFW.glfwGetMouseButton(minecraft.getWindow().handle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (down && !wasDown && my < height - 34) {
            for (Map.Entry<String, int[]> e : Hud.bounds.entrySet()) {
                int[] b = e.getValue();
                if (mx >= b[0] && mx <= b[0] + b[2] && my >= b[1] && my <= b[1] + b[3]) { drag = e.getKey(); offX = mx - b[0]; offY = my - b[1]; }
            }
        }
        if (!down && drag != null) { Config.save(); drag = null; }
        if (drag != null) {
            int nx = mx - offX, ny = my - offY;
            if (snap) { nx = Math.round(nx / (float) s) * s; ny = Math.round(ny / (float) s) * s; }
            guideX = -1; guideY = -1;
            int[] me = Hud.bounds.get(drag);
            if (me != null && dev.astra.Modules.b("interface", "stick")) {
                int bestX = 7, bestY = 7;
                for (Map.Entry<String, int[]> o : Hud.bounds.entrySet()) {
                    if (o.getKey().equals(drag)) continue;
                    int[] b = o.getValue();
                    int[] xs = {b[0], b[0] + b[2] + 2, b[0] + b[2] - me[2], b[0] - me[2] - 2};
                    int[] gx = {b[0], b[0] + b[2], b[0] + b[2], b[0]};
                    for (int i = 0; i < 4; i++) if (Math.abs(xs[i] - nx) < bestX) { bestX = Math.abs(xs[i] - nx); guideX = gx[i]; nxs = xs[i]; }
                    int[] ys = {b[1], b[1] + b[3] + 2, b[1] + b[3] - me[3], b[1] - me[3] - 2};
                    int[] gy = {b[1], b[1] + b[3], b[1] + b[3], b[1]};
                    for (int i = 0; i < 4; i++) if (Math.abs(ys[i] - ny) < bestY) { bestY = Math.abs(ys[i] - ny); guideY = gy[i]; nys = ys[i]; }
                }
                if (guideX >= 0) nx = nxs;
                if (guideY >= 0) ny = nys;
            }
            Config.get.pos.put(drag, new int[]{Math.max(0, nx), Math.max(0, ny)});
        }
        wasDown = down;

        Hud.render(g, true);
        int a = Config.accent();
        for (int[] b : Hud.bounds.values()) {
            g.fill(b[0] - 1, b[1] - 1, b[0] + b[2] + 1, b[1], a); g.fill(b[0] - 1, b[1] + b[3], b[0] + b[2] + 1, b[1] + b[3] + 1, a);
            g.fill(b[0] - 1, b[1], b[0], b[1] + b[3], a); g.fill(b[0] + b[2], b[1], b[0] + b[2] + 1, b[1] + b[3], a);
        }
        if (drag != null) {
            if (guideX >= 0) g.fill(guideX, 0, guideX + 1, height, 0xFFFFFFFF);
            if (guideY >= 0) g.fill(0, guideY, width, guideY + 1, 0xFFFFFFFF);
        }
        String hint = minecraft.player == null ? "Зайдите в мир, чтобы двигать элементы HUD" : "Перетащите элементы мышью. Esc: сохранить и выйти";
        Draw.center(g, hint, width / 2, height - 44, 0xFFFFFFFF);
        super.render(g, mx, my, delta);
    }

    @Override
    public void onClose() {
        Config.save();
        minecraft.setScreen(parent);
    }
}

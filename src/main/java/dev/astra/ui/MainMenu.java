package dev.astra.ui;

import dev.astra.Config;
import dev.astra.Features;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class MainMenu extends AstraScreen {
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath("astra", "textures/logo.png");
    private static final String[] BTN = {"Одиночная игра", "Сетевая игра", "Модули ASTRA"};
    private static final String[] SMALL = {"Настройки", "Редактор HUD", "Выход"};
    private final float[] hover = new float[6];
    private final float[] sx = new float[70], sy = new float[70], ss = new float[70];

    public MainMenu() {
        super("ASTRA CLIENT");
        java.util.Random r = new java.util.Random(7);
        for (int i = 0; i < sx.length; i++) { sx[i] = r.nextFloat(); sy[i] = r.nextFloat(); ss[i] = 0.2f + r.nextFloat(); }
    }

    private float stagger(int i) { return Math.max(0f, Math.min(1f, (System.currentTimeMillis() - opened - i * 70L) / 350f)); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        poll();
        int a = Config.accent();
        long now = System.currentTimeMillis();
        // звёздное небо
        for (int i = 0; i < sx.length; i++) {
            float x = (sx[i] + now / 90000f * ss[i]) % 1f, y = (sy[i] + now / 140000f * ss[i]) % 1f;
            int al = (int) (60 + 70 * Math.sin(now / 700.0 * ss[i] + i));
            g.fill((int) (x * width), (int) (y * height), (int) (x * width) + 1 + (i % 3 == 0 ? 1 : 0), (int) (y * height) + 1 + (i % 3 == 0 ? 1 : 0), (al << 24) | (a & 0xFFFFFF));
        }
        int bw = 260, bh = 28, x0 = width / 2 - bw / 2;
        int y0 = height / 2 - 14;
        int size = Math.max(40, Math.min(96, y0 - 64));
        float bob = (float) Math.sin(now / 900.0) * 3f, ap = stagger(0);
        int ly = y0 - size - 30 + (int) bob - (int) ((1 - ap) * 16);
        for (int r = 3; r >= 1; r--) {
            int pad = r * 10 + (int) (Math.sin(now / 700.0) * 3);
            Draw.rr(g, width / 2 - size / 2 - pad, ly - pad, size + pad * 2, size + pad * 2, ((8 + r * 3) << 24) | (a & 0xFFFFFF));
        }
        g.blit(RenderPipelines.GUI_TEXTURED, LOGO, width / 2 - size / 2, ly, 0f, 0f, size, size, size, size);
        Draw.center(g, "ASTRA CLIENT", width / 2, y0 - 24, 0xFFFFFFFF);
        Draw.center(g, "4.0 RECODE", width / 2, y0 - 13, a);
        for (int i = 0; i < 3; i++) {
            float st = stagger(i + 1);
            int y = y0 + i * (bh + 6) + (int) ((1 - st) * 14);
            boolean h = Draw.in(mx, my, x0, y, bw, bh);
            hover[i] += ((h ? 1f : 0f) - hover[i]) * 0.25f;
            int bg = i == 2 ? Draw.lerp(0xFF1D3447, 0xFF2A4A66, hover[i]) : Draw.lerp(0xFF181A22, 0xFF252833, hover[i]);
            Draw.rr(g, x0, y, bw, bh, bg);
            g.fill(x0 + 2, y + 6, x0 + 4 + (int) (hover[i] * 2), y + bh - 6, a);
            Draw.center(g, BTN[i], width / 2, y + 10, i == 2 ? a : Draw.lerp(0xFFB8BEC8, 0xFFFFFFFF, hover[i]));
            if (h && clickL) {
                switch (i) {
                    case 0 -> minecraft.setScreen(new SelectWorldScreen(this));
                    case 1 -> minecraft.setScreen(new JoinMultiplayerScreen(this));
                    default -> minecraft.setScreen(new Gui(this));
                }
                return;
            }
        }
        int sy2 = y0 + 3 * (bh + 6) + 4, sw = 84;
        for (int i = 0; i < 3; i++) {
            int x = x0 + i * (sw + 4), y = sy2 + (int) ((1 - stagger(4)) * 14);
            boolean h = Draw.in(mx, my, x, y, sw, 24);
            hover[3 + i] += ((h ? 1f : 0f) - hover[3 + i]) * 0.25f;
            Draw.rr(g, x, y, sw, 24, Draw.lerp(0xFF181A22, 0xFF252833, hover[3 + i]));
            Draw.center(g, SMALL[i], x + sw / 2, y + 8, i == 2 ? Draw.lerp(0xFFB8BEC8, 0xFFFF6B8A, hover[3 + i]) : Draw.lerp(0xFF9AA3B0, a, hover[3 + i]));
            if (h && clickL) {
                switch (i) {
                    case 0 -> minecraft.setScreen(new OptionsScreen(this, minecraft.options));
                    case 1 -> minecraft.setScreen(new HudEditor(this));
                    default -> minecraft.stop();
                }
                return;
            }
        }
        Draw.text(g, "ASTRA CLIENT 4.0 RECODE | Minecraft 1.21.11", 6, height - 14, 0xFF5E6B7A);
        String right = Features.shownName() + "  " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        Draw.text(g, right, width - Draw.width(right) - 8, height - 14, 0xFF8A93A0);
        super.render(g, mx, my, delta);
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}

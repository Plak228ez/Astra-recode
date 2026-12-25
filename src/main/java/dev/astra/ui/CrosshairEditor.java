package dev.astra.ui;

import dev.astra.Config;
import dev.astra.Modules;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** Редактор своего прицела: сетка 15x15, ЛКМ рисует, ПКМ стирает. */
public class CrosshairEditor extends AstraScreen {
    public static final String DEFAULT;
    static {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < 15; y++) for (int x = 0; x < 15; x++) sb.append((x == 7 && y != 7 && (y < 5 || y > 9)) || (y == 7 && x != 7 && (x < 5 || x > 9)) ? '1' : '0');
        DEFAULT = sb.toString();
    }
    private final Screen parent;
    private char[] px;

    public CrosshairEditor(Screen parent) {
        super("Редактор прицела");
        this.parent = parent;
        String cur = Modules.s("crosshair", "pixels");
        px = (cur.length() == 225 ? cur : DEFAULT).toCharArray();
    }

    @Override
    protected void init() {
        int y = height / 2 + 112;
        btn("Очистить", width / 2 - 155, y, 100, () -> java.util.Arrays.fill(px, '0'));
        btn("Шаблон", width / 2 - 50, y, 100, () -> px = DEFAULT.toCharArray());
        btn("Готово", width / 2 + 55, y, 100, this::onClose);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        poll();
        int cell = 14, gx = width / 2 - 15 * cell / 2 - 50, gy = height / 2 - 15 * cell / 2 - 14, a = Config.color("crosshair");
        Draw.center(g, "Редактор прицела: ЛКМ рисует, ПКМ стирает", width / 2, gy - 18, 0xFFFFFFFF);
        Draw.rr(g, gx - 6, gy - 6, 15 * cell + 12, 15 * cell + 12, 0xFF14161D);
        for (int i = 0; i < 225; i++) {
            int x = gx + (i % 15) * cell, y = gy + (i / 15) * cell;
            g.fill(x, y, x + cell - 1, y + cell - 1, px[i] == '1' ? a : ((i % 15 + i / 15) % 2 == 0 ? 0xFF1E212B : 0xFF191C25));
            if (Draw.in(mx, my, x, y, cell, cell) && (heldL || heldR)) px[i] = heldL ? '1' : '0';
        }
        int sc = Math.max(1, Modules.i("crosshair", "scale"));
        int pcx = gx + 15 * cell + 70, pcy = gy + 15 * cell / 2;
        Draw.rr(g, pcx - 50, pcy - 50, 100, 100, 0xFF14161D);
        Draw.center(g, "Предпросмотр", pcx, pcy - 64, 0xFF8A93A0);
        for (int i = 0; i < 225; i++) if (px[i] == '1') g.fill(pcx - 7 * sc + (i % 15) * sc, pcy - 7 * sc + (i / 15) * sc, pcx - 7 * sc + (i % 15) * sc + sc, pcy - 7 * sc + (i / 15) * sc + sc, a);
        super.render(g, mx, my, delta);
    }

    @Override
    public void onClose() {
        Config.get.vals.put("crosshair.pixels", new String(px));
        Config.get.vals.put("crosshair.style", "3");
        Config.save();
        minecraft.setScreen(parent);
    }
}

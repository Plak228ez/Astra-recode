package dev.astra.ui;

import dev.astra.Config;
import dev.astra.Features;
import dev.astra.Module;
import dev.astra.Modules;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Главное окно: категории, поиск, карточки модулей. ПКМ открывает настройки и бинд. */
public class Gui extends AstraScreen {
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath("astra", "textures/logo.png");
    private static int cat;
    private static String query = "";
    private static final Map<String, Float> prog = new HashMap<>();
    private final Screen parent;
    private int scroll, wx, wy, ww, wh, px, py;
    private Module open;
    private Module.Setting drag;
    private boolean binding;
    private final boolean[] prevKeys = new boolean[349], prevMouse = new boolean[8];
    private final float[] catHover = new float[4];

    public Gui(Screen parent) {
        super("ASTRA");
        this.parent = parent;
    }

    private void layout() {
        ww = Math.min(width - 24, 600);
        wh = Math.min(height - 24, 350);
        wx = (width - ww) / 2;
        wy = (height - wh) / 2;
        if (open != null) { px = (width - 290) / 2; py = Math.max(6, (height - popupH()) / 2); }
    }

    private int popupH() { return 34 + (open.settings.size() + 2) * 24 + 8; }
    private int rowY(int i) { return py + 30 + i * 24; }
    private static boolean fixed(Module m) { return m.always || m.press != null; }

    @Override
    protected void init() {
        layout();
        if (open == null) {
            EditBox search = new EditBox(font, wx + 124, wy + 12, ww - 136, 18, Component.literal("Поиск"));
            search.setMaxLength(40);
            search.setHint(Component.literal("Поиск функций..."));
            search.setValue(query);
            search.setResponder(v -> { query = v; scroll = 0; });
            addRenderableWidget(search);
            return;
        }
        int row = 1;
        for (Module.Setting s : open.settings) {
            if (s.type == Module.T.TEXT) {
                EditBox box = new EditBox(font, px + 110, rowY(row) + 2, 164, 20, Component.literal(s.label));
                box.setMaxLength(100);
                box.setValue(Modules.s(open.id, s.key));
                final String key = open.id + "." + s.key;
                box.setResponder(v -> Config.get.vals.put(key, v));
                addRenderableWidget(box);
            }
            row++;
        }
    }

    private void openPopup(Module m) { open = m; binding = false; rebuildWidgets(); }
    private void closePopup() { open = null; binding = false; drag = null; Config.save(); rebuildWidgets(); }

    private void toggle(Module m) {
        if (fixed(m)) return;
        boolean on = !Config.get.enabled.contains(m.id);
        if (on) Config.get.enabled.add(m.id); else Config.get.enabled.remove(m.id);
        Config.save();
        Features.toggleMessage(m, on);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        poll();
        layout();
        int a = Config.accent();
        float in = anim();
        Draw.rr(g, wx, wy, ww, wh, 0xF2101218);
        Draw.rr(g, wx, wy, 112, wh, 0xF20B0D12);
        g.fill(wx + 112, wy + 8, wx + 113, wy + wh - 8, 0xFF1C202A);
        g.blit(RenderPipelines.GUI_TEXTURED, LOGO, wx + 10, wy + 10, 0f, 0f, 24, 24, 24, 24);
        Draw.text(g, "ASTRA", wx + 40, wy + 12, 0xFFFFFFFF);
        Draw.text(g, "RECODE 4.0", wx + 40, wy + 23, a);
        for (int i = 0; i < Modules.CATS.length; i++) {
            int y = wy + 52 + i * 26;
            boolean sel = i == cat && query.isBlank(), hover = open == null && Draw.in(mx, my, wx + 8, y, 96, 22);
            catHover[i] += ((hover ? 1f : 0f) - catHover[i]) * 0.25f;
            if (sel) { Draw.rr(g, wx + 8, y, 96, 22, 0xFF1A2430); g.fill(wx + 8, y + 4, wx + 10, y + 18, a); }
            else if (catHover[i] > 0.02f) Draw.rr(g, wx + 8, y, 96, 22, Draw.lerp(0x00161A22, 0xFF161A22, catHover[i]));
            Draw.text(g, Modules.CATS[i], wx + 18, y + 7, sel ? 0xFFFFFFFF : Draw.lerp(0xFF8A93A0, 0xFFD0D5DD, catHover[i]));
            if (hover && clickL) { cat = i; scroll = 0; query = ""; rebuildWidgets(); }
        }
        int enabled = 0;
        for (Module m : Modules.ALL) if (Modules.on(m.id) && !fixed(m)) enabled++;
        Draw.text(g, "Включено: " + enabled, wx + 10, wy + wh - 28, 0xFF8A93A0);
        Draw.text(g, "ПКМ: настройки и бинд", wx + 10, wy + wh - 16, 0xFF566070);

        List<Module> list = new ArrayList<>();
        String q = query.trim().toLowerCase();
        for (Module m : Modules.ALL) if (q.isEmpty() ? m.cat == cat : m.name.toLowerCase().contains(q) || m.id.contains(q)) list.add(m);
        int cx = wx + 124, cw = (ww - 136 - 8) / 2, ch = 32, gap = 8;
        int rows = Math.max(1, (wh - 52 + gap) / (ch + gap));
        int maxScroll = Math.max(0, (list.size() + 1) / 2 - rows);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        for (int k = scroll * 2; k < Math.min(list.size(), (scroll + rows) * 2); k++) {
            Module m = list.get(k);
            int x = cx + (k % 2) * (cw + 8), y = wy + 40 + (k / 2 - scroll) * (ch + gap) + (int) ((1 - in) * 10);
            boolean on = Modules.on(m.id), hover = open == null && Draw.in(mx, my, x, y, cw, ch);
            float p = prog.getOrDefault(m.id, on ? 1f : 0f);
            p += ((on ? 1f : 0f) - p) * 0.3f;
            prog.put(m.id, p);
            Draw.rr(g, x, y, cw, ch, hover ? 0xFF1E212B : Draw.lerp(0xFF13141A, 0xFF1A1C25, p));
            if (on && !fixed(m)) g.fill(x, y + 6, x + 2, y + ch - 6, a);
            Draw.text(g, m.name, x + 12, y + 12, Draw.lerp(0xFF566070, 0xFFFFFFFF, p));
            boolean hasSettings = !m.settings.isEmpty();
            int dots = x + cw - (fixed(m) ? 24 : 62);
            int key = Modules.key(m);
            if (key > 0 && !m.always) {
                String chip = keyName(key);
                Draw.text(g, chip, dots - Draw.width(chip) - 8, y + 12, 0xFF6F7886);
            }
            if (hasSettings) for (int d = 0; d < 3; d++) g.fill(dots + d * 5, y + 15, dots + d * 5 + 2, y + 17, hover ? 0xFFB8BEC8 : 0xFF566070);
            if (!fixed(m)) Draw.toggleAnim(g, x + cw - 40, y + 9, p, a);
            if (hover) {
                boolean onDots = hasSettings && Draw.in(mx, my, dots - 4, y, 26, ch);
                if (clickR || (clickL && (onDots || fixed(m)))) { if (hasSettings || m.press != null) openPopup(m); return; }
                if (clickL) toggle(m);
            }
        }
        if (maxScroll > 0) {
            int bh = wh - 52, th = Math.max(16, bh * rows / ((list.size() + 1) / 2));
            g.fill(wx + ww - 8, wy + 40 + (bh - th) * scroll / maxScroll, wx + ww - 6, wy + 40 + (bh - th) * scroll / maxScroll + th, 0xFF3A4150);
        }
        if (open != null) popup(g, mx, my, a);
        super.render(g, mx, my, delta);
    }

    private void popup(GuiGraphics g, int mx, int my, int a) {
        g.fill(0, 0, width, height, 0x90000000);
        int pw = 290, ph = popupH();
        Draw.rr(g, px, py, pw, ph, 0xFF14161D);
        g.fill(px + 8, py + 26, px + pw - 8, py + 27, 0xFF232733);
        Draw.text(g, open.name, px + 14, py + 11, 0xFFFFFFFF);
        Draw.text(g, "✕", px + pw - 20, py + 11, 0xFF8A93A0);
        if (clickL && !Draw.in(mx, my, px, py, pw, ph)) { closePopup(); return; }
        if (clickL && Draw.in(mx, my, px + pw - 26, py + 4, 22, 20)) { closePopup(); return; }

        int row = 0;
        if (!fixed(open)) {
            boolean on = Modules.on(open.id);
            Draw.text(g, "Включено", px + 14, rowY(row) + 7, 0xFFD0D5DD);
            Draw.toggle(g, px + pw - 44, rowY(row) + 5, on, a);
            if (clickL && Draw.in(mx, my, px, rowY(row), pw, 24)) toggle(open);
        } else Draw.text(g, open.press != null ? "Срабатывает по нажатию клавиши" : "Всегда включено", px + 14, rowY(row) + 7, 0xFF8A93A0);
        row++;
        for (Module.Setting s : open.settings) {
            int y = rowY(row);
            boolean hover = Draw.in(mx, my, px, y, pw, 24);
            Draw.text(g, s.label, px + 14, y + 7, 0xFFD0D5DD);
            String id = open.id, key = id + "." + s.key;
            switch (s.type) {
                case BOOL -> {
                    boolean v = Modules.b(id, s.key);
                    Draw.toggle(g, px + pw - 44, y + 5, v, a);
                    if (hover && clickL) Config.get.vals.put(key, String.valueOf(!v));
                }
                case CYCLE -> {
                    int v = Math.max(0, Math.min(s.max, Modules.i(id, s.key)));
                    Draw.rr(g, px + 130, y + 2, 144, 20, hover ? 0xFF252833 : 0xFF1B1E27);
                    Draw.center(g, s.opts[v], px + 202, y + 8, a);
                    if (hover && clickL) Config.get.vals.put(key, String.valueOf((v + 1) % s.opts.length));
                    if (hover && clickR) Config.get.vals.put(key, String.valueOf((v + s.opts.length - 1) % s.opts.length));
                }
                case INT -> {
                    int v = Modules.i(id, s.key), sx = px + 140, sw = 100;
                    g.fill(sx, y + 11, sx + sw, y + 13, 0xFF2C2F3A);
                    int fillW = sw * (v - s.min) / Math.max(1, s.max - s.min);
                    g.fill(sx, y + 11, sx + fillW, y + 13, a);
                    Draw.rr(g, sx + fillW - 3, y + 7, 6, 10, 0xFFFFFFFF);
                    Draw.text(g, String.valueOf(v), px + 250, y + 7, 0xFFFFFFFF);
                    if (clickL && Draw.in(mx, my, sx - 6, y, sw + 12, 24)) drag = s;
                    if (drag == s && heldL) {
                        int nv = s.min + Math.round((float) (mx - sx) / sw * (s.max - s.min));
                        Config.get.vals.put(key, String.valueOf(Math.max(s.min, Math.min(s.max, nv))));
                    }
                }
                case ACTION -> {
                    Draw.rr(g, px + 130, y + 2, 144, 20, hover ? 0xFF2A4A66 : 0xFF1D3447);
                    Draw.center(g, s.label, px + 202, y + 8, a);
                    if (hover && clickL && s.action != null) s.action.run();
                }
                default -> { }
            }
            row++;
        }
        if (!heldL) drag = null;

        int y = rowY(row);
        boolean hover = Draw.in(mx, my, px, y, pw, 24);
        Draw.text(g, open.hold ? "Клавиша (удерживать)" : open.press != null ? "Клавиша действия" : "Клавиша (вкл/выкл)", px + 14, y + 7, 0xFFD0D5DD);
        Draw.rr(g, px + 190, y + 2, 84, 20, binding ? 0xFF2A4A66 : hover ? 0xFF252833 : 0xFF1B1E27);
        Draw.center(g, binding ? "нажмите..." : keyName(Modules.key(open)), px + 232, y + 8, a);
        if (hover && !binding && clickL) { binding = true; java.util.Arrays.fill(prevKeys, true); java.util.Arrays.fill(prevMouse, true); }
        else if (hover && clickR) { Config.get.keys.put(open.id, -1); Config.save(); }
        if (binding) {
            long win = minecraft.getWindow().handle();
            for (int k = 32; k < prevKeys.length; k++) {
                boolean d = GLFW.glfwGetKey(win, k) == GLFW.GLFW_PRESS;
                if (d && !prevKeys[k]) {
                    if (k != GLFW.GLFW_KEY_ESCAPE) Config.get.keys.put(open.id, (k == GLFW.GLFW_KEY_DELETE || k == GLFW.GLFW_KEY_BACKSPACE) ? -1 : k);
                    binding = false;
                    Config.save();
                }
                prevKeys[k] = d;
            }
            for (int b = 2; b < prevMouse.length; b++) {
                boolean d = GLFW.glfwGetMouseButton(win, b) == GLFW.GLFW_PRESS;
                if (d && !prevMouse[b] && binding) { Config.get.keys.put(open.id, 1000 + b); binding = false; Config.save(); }
                prevMouse[b] = d;
            }
        }
    }

    public static String keyName(int k) {
        if (k <= 0) return "нет";
        if (k >= 1000) { int b = k - 1000; return b == 2 ? "СКМ" : "Мышь " + (b + 1); }
        if (k >= GLFW.GLFW_KEY_F1 && k <= GLFW.GLFW_KEY_F12) return "F" + (k - GLFW.GLFW_KEY_F1 + 1);
        switch (k) {
            case GLFW.GLFW_KEY_SPACE: return "Пробел";
            case GLFW.GLFW_KEY_LEFT_ALT: return "Левый Alt";
            case GLFW.GLFW_KEY_RIGHT_ALT: return "Правый Alt";
            case GLFW.GLFW_KEY_LEFT_SHIFT: return "Левый Shift";
            case GLFW.GLFW_KEY_RIGHT_SHIFT: return "Правый Shift";
            case GLFW.GLFW_KEY_LEFT_CONTROL: return "Левый Ctrl";
            case GLFW.GLFW_KEY_RIGHT_CONTROL: return "Правый Ctrl";
            case GLFW.GLFW_KEY_TAB: return "Tab";
            case GLFW.GLFW_KEY_ENTER: return "Enter";
            case GLFW.GLFW_KEY_UP: return "Вверх";
            case GLFW.GLFW_KEY_DOWN: return "Вниз";
            case GLFW.GLFW_KEY_LEFT: return "Влево";
            case GLFW.GLFW_KEY_RIGHT: return "Вправо";
            default: break;
        }
        String n = GLFW.glfwGetKeyName(k, 0);
        return n != null ? n.toUpperCase() : "Клавиша " + k;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (open == null) scroll -= (int) Math.signum(sy);
        return true;
    }

    @Override
    public void onClose() {
        if (binding) { binding = false; return; }
        if (open != null) { closePopup(); return; }
        Config.save();
        minecraft.setScreen(parent);
    }
}

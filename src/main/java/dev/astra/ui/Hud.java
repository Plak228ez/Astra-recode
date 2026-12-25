package dev.astra.ui;

import dev.astra.Config;
import dev.astra.Features;
import dev.astra.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class Hud {
    public static final Map<String, int[]> bounds = new LinkedHashMap<>();
    private static final String[] DIRS = {"Юг", "Юго-запад", "Запад", "Северо-запад", "Север", "Северо-восток", "Восток", "Юго-восток"};
    private static final long[] clicks = new long[64];
    private static int clickIdx;
    private static boolean wasAttack;
    private static long speedTime;
    private static final long START = System.currentTimeMillis();
    private static final List<Object[]> notes = new ArrayList<>();

    public static void notify(String text, boolean on) {
        notes.add(new Object[]{text, System.currentTimeMillis(), on});
        if (notes.size() > 4) notes.remove(0);
    }

    private static void drawNotes(GuiGraphics g) {
        long now = System.currentTimeMillis();
        notes.removeIf(n -> now - (long) n[1] > 2600);
        int y = g.guiHeight() - 40 - notes.size() * 26;
        for (Object[] n : notes) {
            long age = now - (long) n[1];
            float in = Math.min(1f, age / 250f), out = age > 2300 ? 1f - (age - 2300) / 300f : 1f;
            String t = (String) n[0];
            int w = Draw.width(t) + 30, x = g.guiWidth() - (int) ((w + 10) * in * out);
            Draw.rr(g, x, y, w, 22, 0xE6101218);
            g.fill(x + 3, y + 4, x + 5, y + 18, (boolean) n[2] ? 0xFF4CE0A0 : 0xFFFF6B8A);
            Draw.text(g, t, x + 12, y + 7, 0xFFFFFFFF);
            y += 26;
        }
    }
    private static double lastX, lastZ, speed;

    /** Панель: позиция хранится в конфиге, dx/dy отрицательные = от правого края. */
    private static int[] box(GuiGraphics g, String id, int dx, int dy, int w, int h) {
        int[] p = Config.get.pos.getOrDefault(id, new int[]{dx < 0 ? g.guiWidth() + dx - w : dx, dy});
        int x = Math.max(0, Math.min(p[0], g.guiWidth() - w)), y = Math.max(0, Math.min(p[1], g.guiHeight() - h));
        bounds.put(id, new int[]{x, y, w, h});
        if (Modules.b(id, "bg")) {
            Draw.rr(g, x, y, w, h, 0xB4101218);
            g.fill(x + 3, y + h - 2, x + w - 3, y + h - 1, Config.color(id));
        }
        return new int[]{x, y};
    }

    private static void line(GuiGraphics g, String id, int dx, int dy, String label, String value) {
        int w = Draw.width(label) + Draw.width(value) + 20;
        int[] p = box(g, id, dx, dy, w, 18);
        Draw.text(g, label, p[0] + 7, p[1] + 5, Config.color(id));
        Draw.text(g, value, p[0] + 13 + Draw.width(label), p[1] + 5, 0xFFFFFFFF);
    }

    private static void key(GuiGraphics g, String s, int x, int y, int w, int h, boolean down, int accent) {
        Draw.rr(g, x, y, w, h, down ? accent : 0xB4101218);
        Draw.text(g, s, x + (w - Draw.width(s)) / 2, y + (h - 8) / 2, down ? 0xFF000000 : 0xFFFFFFFF);
    }

    private static String time(int ticks) {
        int s = ticks / 20;
        return s > 86400 ? "∞" : (s / 60) + ":" + String.format("%02d", s % 60);
    }

    public static void render(GuiGraphics g, boolean editing) {
        Minecraft mc = Minecraft.getInstance();
        if (!editing && mc.screen != null && !(mc.screen instanceof ChatScreen)) return;
        bounds.clear();
        var p = mc.player;
        if (p == null || mc.level == null) return;

        long ms = System.currentTimeMillis();
        boolean attack = mc.options.keyAttack.isDown();
        if (attack && !wasAttack) clicks[clickIdx++ & 63] = ms;
        wasAttack = attack;
        if (ms - speedTime >= 250) {
            double ddx = p.getX() - lastX, ddz = p.getZ() - lastZ;
            speed = Math.sqrt(ddx * ddx + ddz * ddz) / ((ms - speedTime) / 1000.0);
            lastX = p.getX(); lastZ = p.getZ(); speedTime = ms;
        }
        Font f = mc.font;

        if (Modules.on("watermark")) line(g, "watermark", 8, 8, "ASTRA 4.0", Features.shownName());
        if (Modules.on("fps")) line(g, "fps", 8, 30, "FPS", String.valueOf(Features.fps()));
        if (Modules.on("coords")) {
            String c = Features.streamer("coords") ? "скрыто" : Modules.b("coords", "dec")
                    ? String.format(Locale.ROOT, "%.1f %.1f %.1f", p.getX(), p.getY(), p.getZ())
                    : p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ();
            line(g, "coords", 8, 52, "XYZ", c);
        }
        if (Modules.on("direction")) {
            float yaw = ((p.getYRot() % 360f) + 360f) % 360f;
            line(g, "direction", 8, 74, "Взгляд", DIRS[Math.round(yaw / 45f) % 8]);
        }
        if (Modules.on("cps")) {
            int n = 0;
            for (long c : clicks) if (ms - c < 1000) n++;
            line(g, "cps", 8, 96, "CPS", String.valueOf(n));
        }
        if (Modules.on("ping")) {
            String ping = "-";
            var conn = mc.getConnection();
            if (conn != null) {
                var info = conn.getPlayerInfo(p.getUUID());
                if (info != null) ping = info.getLatency() + " мс";
            }
            line(g, "ping", 8, 118, "Пинг", ping);
        }
        if (Modules.on("speed")) line(g, "speed", 8, 140, "Скорость", String.format(Locale.ROOT, "%.1f б/с", speed));
        if (Modules.on("clock")) line(g, "clock", 8, 162, "Время", LocalTime.now().format(DateTimeFormatter.ofPattern(Modules.b("clock", "sec") ? "HH:mm:ss" : "HH:mm")));
        if (Modules.on("playtime")) { long m = (ms - START) / 60000; line(g, "playtime", 8, 184, "Сессия", (m / 60) + "ч " + (m % 60) + "м"); }
        if (Modules.on("server")) line(g, "server", 8, 206, "Сервер", Features.streamer("server") ? "скрыто" : Features.server.isEmpty() ? "одиночная" : Features.server);

        if (Modules.on("keys")) {
            boolean mouse = Modules.b("keys", "mouse");
            int[] b = box(g, "keys", 8, 228, 62, mouse ? 64 : 52);
            var o = mc.options;
            int a = Config.color("keys");
            key(g, "W", b[0] + 22, b[1] + 2, 18, 18, o.keyUp.isDown(), a);
            key(g, "A", b[0] + 2, b[1] + 22, 18, 18, o.keyLeft.isDown(), a);
            key(g, "S", b[0] + 22, b[1] + 22, 18, 18, o.keyDown.isDown(), a);
            key(g, "D", b[0] + 42, b[1] + 22, 18, 18, o.keyRight.isDown(), a);
            key(g, "ПРОБЕЛ", b[0] + 2, b[1] + 42, 58, 8, o.keyJump.isDown(), a);
            if (mouse) {
                key(g, "ЛКМ", b[0] + 2, b[1] + 52, 28, 10, o.keyAttack.isDown(), a);
                key(g, "ПКМ", b[0] + 32, b[1] + 52, 28, 10, o.keyUse.isDown(), a);
            }
        }
        if (Modules.on("armor")) {
            boolean dur = Modules.b("armor", "dur");
            int[] b = box(g, "armor", 8, 300, 86, dur ? 32 : 22);
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < 4; i++) {
                ItemStack s = p.getItemBySlot(slots[i]);
                int ix = b[0] + 3 + i * 20;
                g.renderItem(s, ix, b[1] + 2);
                if (dur && s.isDamageableItem()) Draw.text(g, String.valueOf(s.getMaxDamage() - s.getDamageValue()), ix, b[1] + 21, 0xFFB8C4D0);
            }
        }
        if (Modules.on("effects")) {
            List<String> rows = new ArrayList<>();
            boolean timer = Modules.b("effects", "timer");
            for (var e : p.getActiveEffects()) {
                String n = Component.translatable(e.getDescriptionId()).getString();
                rows.add(n + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "") + (timer ? "  " + time(e.getDuration()) : ""));
            }
            if (rows.isEmpty() && editing) rows.add("Нет активных эффектов");
            if (!rows.isEmpty()) {
                int w = 40;
                for (String r : rows) w = Math.max(w, Draw.width(r) + 16);
                int[] b = box(g, "effects", -8, 8, w, rows.size() * 12 + 8);
                for (int i = 0; i < rows.size(); i++) Draw.text(g, rows.get(i), b[0] + 8, b[1] + 5 + i * 12, 0xFFFFFFFF);
            }
        }
        if (Modules.on("nearby")) {
            List<String> rows = new ArrayList<>();
            List<AbstractClientPlayer> who = new ArrayList<>();
            double radius = Modules.i("nearby", "radius");
            List<AbstractClientPlayer> list = new ArrayList<>();
            for (var o : mc.level.players()) if (o != p && p.distanceTo(o) <= radius) list.add(o);
            list.sort((a2, c2) -> Float.compare(p.distanceTo(a2), p.distanceTo(c2)));
            for (var o : list) {
                if (rows.size() >= Modules.i("nearby", "max")) break;
                String s2 = o.getName().getString();
                if (Modules.b("nearby", "dist")) s2 += "  " + Math.round(p.distanceTo(o)) + " м";
                if (Modules.b("nearby", "hp")) s2 += "  " + Math.round(o.getHealth()) + " HP";
                rows.add(s2);
                who.add(o);
            }
            if (rows.isEmpty() && editing) rows.add("Рядом никого");
            if (!rows.isEmpty()) {
                boolean heads = Modules.b("nearby", "heads");
                int rh = heads ? 16 : 12, hx = heads ? 16 : 0, w = 60;
                for (String r : rows) w = Math.max(w, Draw.width(r) + 16 + hx);
                int[] b = box(g, "nearby", -8, 90, w, rows.size() * rh + 8);
                for (int i = 0; i < rows.size(); i++) {
                    int ry = b[1] + 4 + i * rh;
                    if (heads && i < who.size()) PlayerFaceRenderer.draw(g, who.get(i).getSkin(), b[0] + 6, ry, 12);
                    Draw.text(g, rows.get(i), b[0] + 8 + hx, ry + (heads ? 2 : 1), 0xFFFFFFFF);
                }
            }
        }
        if (Modules.on("targethud")) {
            LivingEntity t = Features.currentTarget();
            if (t != null || editing) {
                boolean head = Modules.b("targethud", "head") && (t == null || t instanceof AbstractClientPlayer);
                String name = t != null ? t.getName().getString() : "Игрок";
                float hp = t != null ? t.getHealth() : 20f, max = t != null ? Math.max(1f, t.getMaxHealth()) : 20f;
                int hx = head ? 30 : 0, w = Math.max(120, Draw.width(name) + hx + 20);
                int[] b = box(g, "targethud", g.guiWidth() / 2 + 24, g.guiHeight() / 2 + 24, w, 40);
                if (head) {
                    if (t instanceof AbstractClientPlayer ap) PlayerFaceRenderer.draw(g, ap.getSkin(), b[0] + 6, b[1] + 6, 24);
                    else Draw.rr(g, b[0] + 6, b[1] + 6, 24, 24, 0xFF2C2F3A);
                }
                Draw.text(g, name, b[0] + hx + 8, b[1] + 6, 0xFFFFFFFF);
                float frac = Math.max(0f, Math.min(1f, hp / max));
                int bw = w - hx - 16, col = frac > 0.6f ? 0xFF4CE0A0 : frac > 0.3f ? 0xFFFFC857 : 0xFFFF6B8A;
                g.fill(b[0] + hx + 8, b[1] + 19, b[0] + hx + 8 + bw, b[1] + 23, 0xFF2C2F3A);
                g.fill(b[0] + hx + 8, b[1] + 19, b[0] + hx + 8 + (int) (bw * frac), b[1] + 23, col);
                String info = Math.round(hp) + " HP" + (Modules.b("targethud", "dist") && t != null ? "  " + Math.round(p.distanceTo(t)) + " м" : "");
                Draw.text(g, info, b[0] + hx + 8, b[1] + 27, 0xFFB8C4D0);
            }
        }
        if (Modules.on("itemcounter")) {
            Object[][] defs = {{"totem", Items.TOTEM_OF_UNDYING}, {"pearl", Items.ENDER_PEARL}, {"apple", Items.GOLDEN_APPLE}, {"xp", Items.EXPERIENCE_BOTTLE}, {"crystal", Items.END_CRYSTAL}};
            List<Item> items = new ArrayList<>();
            for (Object[] d : defs) if (Modules.b("itemcounter", (String) d[0])) items.add((Item) d[1]);
            if (!items.isEmpty()) {
                int[] b = box(g, "itemcounter", 8, 340, 50, items.size() * 18 + 6);
                var inv = p.getInventory();
                for (int i = 0; i < items.size(); i++) {
                    int n = 0;
                    for (int k = 0; k < inv.getContainerSize(); k++) { ItemStack st = inv.getItem(k); if (st.is(items.get(i))) n += st.getCount(); }
                    g.renderItem(new ItemStack(items.get(i)), b[0] + 4, b[1] + 3 + i * 18);
                    Draw.text(g, "x" + n, b[0] + 24, b[1] + 8 + i * 18, n == 0 ? 0xFF6F7886 : 0xFFFFFFFF);
                }
            }
        }
        if (Modules.on("combo")) {
            int c = Features.combo();
            String v = "x" + c + (Modules.b("combo", "reach") && c > 0 ? "  " + String.format(Locale.ROOT, "%.1f", Features.reach()) + " м" : "");
            line(g, "combo", 8, 364, "Combo", v);
        }
        if (Modules.on("inventory")) {
            int[] b = box(g, "inventory", -8, 200, 9 * 18 + 8, 3 * 18 + 8);
            for (int i = 0; i < 27; i++) {
                ItemStack s = p.getInventory().getItem(9 + i);
                int ix = b[0] + 4 + (i % 9) * 18, iy = b[1] + 4 + (i / 9) * 18;
                g.renderItem(s, ix + 1, iy + 1);
                g.renderItemDecorations(f, s, ix + 1, iy + 1);
            }
        }
        if (!editing) drawNotes(g);
    }

    /** Красная виньетка при низком здоровье. */
    public static void lowHp(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!Modules.on("lowhp") || mc.player == null || mc.screen != null) return;
        float hp = mc.player.getHealth(), limit = Modules.i("lowhp", "hp");
        if (hp > limit || hp <= 0) return;
        float k = 1f - hp / limit, pulse = 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 220.0);
        int a = (int) (150 * k * pulse), h = g.guiHeight() / 4;
        g.fillGradient(0, 0, g.guiWidth(), h, (a << 24) | 0xFF2030, 0x00FF2030);
        g.fillGradient(0, g.guiHeight() - h, g.guiWidth(), g.guiHeight(), 0x00FF2030, (a << 24) | 0xFF2030);
    }

    /** Режим «Рамки» для Aspect Ratio (режим «Растяжение» работает через миксин). */
    public static void bars(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!Modules.on("aspect") || Modules.i("aspect", "mode") != 1 || mc.level == null || mc.screen != null) return;
        double target = Features.aspect();
        int w = g.guiWidth(), h = g.guiHeight();
        double cur = (double) w / h;
        if (target < cur) {
            int bar = (int) ((w - h * target) / 2);
            g.fill(0, 0, bar, h, 0xFF000000); g.fill(w - bar, 0, w, h, 0xFF000000);
        } else {
            int bar = (int) ((h - w / target) / 2);
            g.fill(0, 0, w, bar, 0xFF000000); g.fill(0, h - bar, w, h, 0xFF000000);
        }
    }

    public static void crosshair(GuiGraphics g) {
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2, a = Config.color("crosshair");
        int s = Modules.i("crosshair", "size"), gap = Modules.i("crosshair", "gap");
        switch (Modules.i("crosshair", "style")) {
            case 0 -> {
                g.fill(cx - gap - s, cy, cx - gap, cy + 1, a); g.fill(cx + gap + 1, cy, cx + gap + s + 1, cy + 1, a);
                g.fill(cx, cy - gap - s, cx + 1, cy - gap, a); g.fill(cx, cy + gap + 1, cx + 1, cy + gap + s + 1, a);
            }
            case 1 -> g.fill(cx - 1, cy - 1, cx + 2, cy + 2, a);
            case 3 -> {
                String px = Modules.s("crosshair", "pixels");
                if (px.length() != 225) px = CrosshairEditor.DEFAULT;
                int sc = Math.max(1, Modules.i("crosshair", "scale"));
                for (int i = 0; i < 225; i++) {
                    if (px.charAt(i) != '1') continue;
                    int y = cy - 7 * sc + (i / 15) * sc;
                    g.fill(cx - 7 * sc + (i % 15) * sc, y, cx - 7 * sc + (i % 15) * sc + sc, y + sc, a);
                }
            }
            default -> {
                int r = Math.max(2, s);
                g.fill(cx - r, cy - r, cx + r + 1, cy - r + 1, a); g.fill(cx - r, cy + r, cx + r + 1, cy + r + 1, a);
                g.fill(cx - r, cy - r + 1, cx - r + 1, cy + r, a); g.fill(cx + r, cy - r + 1, cx + r + 1, cy + r, a);
            }
        }
    }
}

package dev.astra;

import dev.astra.mixin.ContainerAccessor;
import dev.astra.ui.Gui;
import dev.astra.ui.HudEditor;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.Screen;
import dev.astra.ui.CrosshairEditor;
import dev.astra.ui.Hud;
import dev.astra.ui.MainMenu;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.entity.player.Inventory;
import java.util.WeakHashMap;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.glfw.GLFW;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Вся логика модулей: тики, события, эффекты. */
public class Features {
    public static volatile String server = "";
    private static boolean flActive, zooming, gaveVision, wasJumping;
    private static float lockYaw, lockPitch, camYaw, camPitch;
    private static int tick, clickCd, cmdTicks, afkTicks, savedFov;
    private static double lx, ly, lz;
    private static Entity target;
    private static long targetTime;
    private static KeyMapping heldClick;
    private static int frames, fpsValue, combo, savedFov2;
    private static long fpsTime = System.nanoTime(), lastHit, shownTime;
    private static float lastReach;
    private static LivingEntity shown;
    private static boolean zoomHeld;
    private static double curFov;
    private static final Map<Screen, Long> animStart = new WeakHashMap<>();
    private static final Map<String, Boolean> keyState = new HashMap<>();

    /** Клавиши 32..348 и кнопки мыши (код 1000 + номер кнопки, СКМ = 1002). */
    public static boolean down(int key) {
        if (key <= 0) return false;
        long w = Minecraft.getInstance().getWindow().handle();
        if (key >= 1000) return GLFW.glfwGetMouseButton(w, key - 1000) == GLFW.GLFW_PRESS;
        return GLFW.glfwGetKey(w, key) == GLFW.GLFW_PRESS;
    }

    public static int fps() { return fpsValue; }
    public static int combo() { return System.currentTimeMillis() - lastHit > 3000 ? 0 : combo; }
    public static float reach() { return lastReach; }
    public static void openCrosshairEditor() { Minecraft mc = Minecraft.getInstance(); mc.setScreen(new CrosshairEditor(mc.screen)); }

    public static void toggleMessage(Module m, boolean on) {
        String text = m.name + (on ? ": включено" : ": выключено");
        if (Modules.b("interface", "notify")) Hud.notify(text, on);
        else if (Minecraft.getInstance().player != null) Minecraft.getInstance().player.displayClientMessage(Component.literal(text), true);
    }

    /** Колёсико при зажатом Zoom меняет уровень приближения. */
    public static boolean zoomScroll(double dy) {
        Minecraft mc = Minecraft.getInstance();
        if (!zoomHeld || mc.screen != null || !Modules.on("zoom") || !Modules.b("zoom", "scroll") || dy == 0) return false;
        int nv = Math.max(30, Math.min(90, Modules.i("zoom", "fov") - (int) Math.signum(dy) * 4));
        Config.get.vals.put("zoom.fov", String.valueOf(nv));
        return true;
    }

    public static void openEditor() { Minecraft mc = Minecraft.getInstance(); mc.setScreen(new HudEditor(mc.screen)); }

    public static void applyOptimize() {
        Minecraft mc = Minecraft.getInstance();
        mc.options.renderDistance().set(Modules.i("optimize", "dist"));
        if (Modules.b("optimize", "shadows")) mc.options.entityShadows().set(false);
        if (Modules.b("optimize", "vsync")) mc.options.enableVsync().set(false);
        mc.options.save();
    }

    public static boolean streamer(String opt) { return Modules.on("streamer") && Modules.b("streamer", opt); }
    public static String alias() { String a = Modules.s("streamer", "alias"); return a.isBlank() ? "Protected" : a; }

    public static String realName() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null ? mc.player.getName().getString() : Config.get.lastName;
    }

    /** Ник для показа в HUD и Discord с учётом Streamer Mode. */
    public static String shownName() {
        if (streamer("name")) return alias();
        String n = Modules.s("interface", "nick");
        return n.isBlank() ? (realName().isBlank() ? "Игрок" : realName()) : n;
    }

    public static ParticleOptions particle(String id) {
        return Particles.TYPES[Math.max(0, Math.min(Particles.TYPES.length - 1, Modules.i(id, "particle")))];
    }

    public static double aspect() {
        int r = Modules.i("aspect", "ratio");
        return r >= 5 ? Math.max(0.5, Modules.i("aspect", "custom") / 100.0) : new double[]{4 / 3.0, 5 / 4.0, 1.0, 1.6, 21 / 9.0}[Math.max(0, r)];
    }

    /** Цель для TargetHUD: показывается, пока на неё наведён прицел, и ещё 3 секунды после. */
    public static LivingEntity currentTarget() {
        if (shown != null && shown.isAlive() && System.currentTimeMillis() - shownTime < 3000) return shown;
        return null;
    }

    private static void markTarget(LivingEntity le) { shown = le; shownTime = System.currentTimeMillis(); }

    public static void init() {
        ClientTickEvents.START_CLIENT_TICK.register(Features::start);
        ClientTickEvents.END_CLIENT_TICK.register(Features::end);

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && level == mc.level) {
                target = entity;
                targetTime = System.currentTimeMillis();
                if (entity instanceof LivingEntity le) markTarget(le);
                long now = System.currentTimeMillis();
                combo = (now - lastHit > 3000) ? 1 : combo + 1;
                lastHit = now;
                lastReach = player.distanceTo(entity);
                if (Modules.on("hitbubble")) {
                    int n = Modules.i("hitbubble", "count");
                    for (int i = 0; i < n; i++) {
                        double th = Math.random() * Math.PI * 2, ph = Math.acos(2 * Math.random() - 1);
                        mc.level.addParticle(particle("hitbubble"), entity.getX(), entity.getY() + entity.getBbHeight() * 0.6, entity.getZ(),
                                Math.sin(ph) * Math.cos(th) * 0.15, Math.cos(ph) * 0.15, Math.sin(ph) * Math.sin(th) * 0.15);
                    }
                }
            }
            return InteractionResult.PASS;
        });

        WorldRenderEvents.START_MAIN.register(ctx -> {
            frames++;
            long n = System.nanoTime();
            if (n - fpsTime >= 1_000_000_000L) { fpsValue = frames; frames = 0; fpsTime = n; }
        });

        // Item Scroller: колесо над слотом переносит предмет или стак; Animations: анимации экранов
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            animate(screen);
            if (screen instanceof AbstractContainerScreen<?> cs) {
                ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, hx, vy) -> {
                    if (!Modules.on("itemscroller") || client.player == null || client.gameMode == null || vy == 0) return true;
                    var menu = cs.getMenu();
                    int left = ((ContainerAccessor) (Object) cs).astra$left(), top = ((ContainerAccessor) (Object) cs).astra$top();
                    for (Slot sl : menu.slots) {
                        if (mx >= left + sl.x && mx < left + sl.x + 16 && my >= top + sl.y && my < top + sl.y + 16) {
                            boolean stack = Modules.i("itemscroller", "mode") == 1 || down(GLFW.GLFW_KEY_LEFT_SHIFT) || down(GLFW.GLFW_KEY_RIGHT_SHIFT);
                            scrollMove(client, menu, sl, vy > 0, stack);
                            return false;
                        }
                    }
                    return true;
                });
            }
        });

        // Streamer Mode и время в чате (стили сообщения сохраняются)
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> overlay ? message : transform(message));
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, time) -> {
            if (!streamer("name") && !Modules.on("chattime")) return true;
            Minecraft.getInstance().gui.getChat().addMessage(transform(message));
            return false;
        });
    }

    // ---------- Item Scroller ----------
    private static int group(AbstractContainerMenu menu, Slot s) {
        if (s instanceof ResultSlot) return 0;
        if (menu instanceof InventoryMenu) return s.index >= 36 && s.index <= 44 ? 2 : (s.index >= 9 && s.index <= 35 ? 1 : 0);
        return s.container instanceof Inventory ? 1 : 2;
    }

    private static boolean accepts(Slot dst, ItemStack st) {
        if (!dst.mayPlace(st)) return false;
        ItemStack cur = dst.getItem();
        return cur.isEmpty() || (ItemStack.isSameItemSameComponents(cur, st) && cur.getCount() < cur.getMaxStackSize());
    }

    private static void quick(Minecraft mc, AbstractContainerMenu menu, Slot s) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, s.index, 0, ClickType.QUICK_MOVE, mc.player);
    }

    private static void pick(Minecraft mc, AbstractContainerMenu menu, int slot, int button) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, button, ClickType.PICKUP, mc.player);
    }

    /** Колесо вверх: из слота в другой инвентарь. Вниз: из другого инвентаря в этот слот. */
    private static void scrollMove(Minecraft mc, AbstractContainerMenu menu, Slot hov, boolean up, boolean stack) {
        int g = group(menu, hov);
        if (g == 0) return;
        int other = g == 1 ? 2 : 1;
        Slot src = null, dst = null;
        if (up) {
            if (!hov.hasItem()) return;
            if (stack) { quick(mc, menu, hov); return; }
            src = hov;
            ItemStack st = hov.getItem();
            for (Slot s : menu.slots) if (dst == null && group(menu, s) == other && s.hasItem() && accepts(s, st)) dst = s;
            for (Slot s : menu.slots) if (dst == null && group(menu, s) == other && !s.hasItem() && accepts(s, st)) dst = s;
        } else {
            for (Slot s : menu.slots) {
                if (src == null && group(menu, s) == other && s.hasItem() && (!hov.hasItem() || ItemStack.isSameItemSameComponents(s.getItem(), hov.getItem()))) src = s;
            }
            if (src == null) return;
            if (stack) { quick(mc, menu, src); return; }
            if (accepts(hov, src.getItem())) dst = hov;
        }
        if (src == null || dst == null) return;
        pick(mc, menu, src.index, 0);
        pick(mc, menu, dst.index, 1);
        pick(mc, menu, src.index, 0);
    }

    // ---------- Animations ----------
    private static boolean pushed;

    private static boolean animFor(Screen s) {
        if (s instanceof net.minecraft.client.gui.screens.ChatScreen || s instanceof DeathScreen) return false;
        if (s instanceof AbstractContainerScreen) return Modules.b("animations", "inv");
        if (s instanceof Gui || s instanceof HudEditor || s instanceof CrosshairEditor) return Modules.b("animations", "client");
        if (s instanceof MainMenu || s instanceof PauseScreen || s instanceof TitleScreen) return Modules.b("animations", "menu");
        return Modules.b("animations", "other");
    }

    private static float animT(Screen s) {
        Long st = animStart.get(s);
        if (st == null) return 1f;
        return Math.min(1f, (System.currentTimeMillis() - st) / (float) Math.max(50, Modules.i("animations", "time")));
    }

    private static void animate(Screen screen) {
        if (!Modules.on("animations") || !animFor(screen)) return;
        animStart.putIfAbsent(screen, System.currentTimeMillis());
        ScreenEvents.beforeRender(screen).register((s, g, mx, my, d) -> {
            float t = animT(s);
            if (t >= 1f) return;
            float e = 1 - (1 - t) * (1 - t) * (1 - t);
            g.pose().pushMatrix();
            pushed = true;
            int style = Modules.i("animations", "style");
            if (style == 0) {
                float sc = 0.93f + 0.07f * e;
                g.pose().translate(s.width / 2f, s.height / 2f);
                g.pose().scale(sc, sc);
                g.pose().translate(-s.width / 2f, -s.height / 2f);
            } else if (style == 1) {
                g.pose().translate(0f, (1 - e) * s.height * 0.08f);
            }
        });
        ScreenEvents.afterRender(screen).register((s, g, mx, my, d) -> {
            if (!pushed) return;
            pushed = false;
            g.pose().popMatrix();
            float t = animT(s);
            int a = (int) ((1 - t) * (1 - t) * 150);
            if (a > 0) g.fill(0, 0, s.width, s.height, a << 24);
        });
    }

    private static Component transform(Component message) {
        String real = realName();
        boolean protect = streamer("name") && !real.isBlank() && message.getString().contains(real);
        boolean stamp = Modules.on("chattime");
        if (!protect && !stamp) return message;
        Component body = message;
        if (protect) {
            final String alias = alias();
            MutableComponent out = Component.empty();
            message.visit((style, text) -> {
                out.append(Component.literal(text.replace(real, alias)).withStyle(style));
                return Optional.<Boolean>empty();
            }, Style.EMPTY);
            body = out;
        }
        if (!stamp) return body;
        String f = Modules.b("chattime", "sec") ? "HH:mm:ss" : "HH:mm";
        return Component.literal("[" + LocalTime.now().format(DateTimeFormatter.ofPattern(f)) + "] ").append(body);
    }

    // ---------- Elytra Swap ----------
    private static boolean chestplate(ItemStack st) {
        return !st.isEmpty() && BuiltInRegistries.ITEM.getKey(st.getItem()).getPath().endsWith("_chestplate");
    }

    public static void swapElytra() {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.gameMode == null || mc.screen != null) return;
        var menu = p.inventoryMenu;
        boolean wearing = p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
        int found = -1;
        for (int s = 9; s <= 44 && found < 0; s++) {
            ItemStack st = menu.getSlot(s).getItem();
            if (wearing ? chestplate(st) : st.is(Items.ELYTRA)) found = s;
        }
        if (found < 0) { p.displayClientMessage(Component.literal(wearing ? "Elytra Swap: нет нагрудника" : "Elytra Swap: нет элитр"), true); return; }
        mc.gameMode.handleInventoryMouseClick(menu.containerId, found, 0, ClickType.PICKUP, p);
        mc.gameMode.handleInventoryMouseClick(menu.containerId, 6, 0, ClickType.PICKUP, p);
        mc.gameMode.handleInventoryMouseClick(menu.containerId, found, 0, ClickType.PICKUP, p);
    }

    // ---------- Target ESP ----------
    private static void esp(net.minecraft.client.multiplayer.ClientLevel lvl, Entity t) {
        ParticleOptions part = particle("targetesp");
        double r = Math.max(0.3, Modules.i("targetesp", "radius") / 100.0), h = t.getBbHeight();
        double tx = t.getX(), ty = t.getY(), tz = t.getZ(), a = tick * 0.3;
        switch (Modules.i("targetesp", "effect")) {
            case 1 -> {
                for (int i = 0; i < 3; i++) {
                    double f = ((tick * 0.04 + i / 3.0) % 1.0), ang = f * Math.PI * 6;
                    lvl.addParticle(part, tx + Math.cos(ang) * r, ty + f * h, tz + Math.sin(ang) * r, 0, 0, 0);
                }
            }
            case 2 -> {
                for (int i = 0; i < 3; i++) lvl.addParticle(part, tx + (Math.random() - 0.5) * 0.3, ty + Math.random() * (h + 1.2), tz + (Math.random() - 0.5) * 0.3, 0, 0.02, 0);
            }
            case 3 -> {
                for (int k = 0; k < 3; k++) {
                    double ang = (k % 2 == 0 ? a : -a) + k, yy = ty + h * (0.2 + 0.3 * k);
                    lvl.addParticle(part, tx + Math.cos(ang) * r, yy, tz + Math.sin(ang) * r, 0, 0, 0);
                    lvl.addParticle(part, tx + Math.cos(ang + Math.PI) * r, yy, tz + Math.sin(ang + Math.PI) * r, 0, 0, 0);
                }
            }
            case 4 -> {
                for (int i = 0; i < 6; i++) {
                    double ang = Math.PI * 2 * i / 6 + a * 0.3, up = (i % 2 == 0) ? 0.35 : 0.1;
                    lvl.addParticle(part, tx + Math.cos(ang) * r * 0.7, ty + h + 0.1 + up, tz + Math.sin(ang) * r * 0.7, 0, 0, 0);
                }
            }
            case 5 -> {
                for (int i = 0; i < 3; i++) {
                    double ang = a + i * 2.094, tilt = i * 1.047;
                    lvl.addParticle(part, tx + Math.cos(ang) * r * Math.cos(tilt), ty + h / 2 + Math.sin(ang) * r * 0.8, tz + Math.cos(ang) * r * Math.sin(tilt), 0, 0, 0);
                }
            }
            default -> {
                double yy = ty + h * (0.5 + 0.5 * Math.sin(tick * 0.1));
                for (int i = 0; i < 2; i++) lvl.addParticle(part, tx + Math.cos(a + i * Math.PI) * r, yy, tz + Math.sin(a + i * Math.PI) * r, 0, 0, 0);
            }
        }
    }

    // ---------- Auto Clicker ----------
    private static void clicker(Minecraft mc, boolean on) {
        if (heldClick != null) { heldClick.setDown(false); heldClick = null; }
        if (!on || mc.screen != null) return;
        var p = mc.player;
        boolean right = Modules.i("autoclick", "button") == 1;
        boolean hold = Modules.i("autoclick", "mode") == 1;
        long win = mc.getWindow().handle();
        boolean physical = GLFW.glfwGetMouseButton(win, right ? GLFW.GLFW_MOUSE_BUTTON_RIGHT : GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (hold && !physical) { clickCd = 0; return; }
        if (--clickCd > 0) return;
        clickCd = Math.max(1, 20 / Math.max(1, Modules.i("autoclick", "cps")));
        if (!right && mc.hitResult instanceof EntityHitResult e && mc.gameMode != null) {
            mc.gameMode.attack(p, e.getEntity());
            p.swing(InteractionHand.MAIN_HAND);
            return;
        }
        KeyMapping km = right ? mc.options.keyUse : mc.options.keyAttack;
        km.setDown(true);
        KeyMapping.click(KeyBindingHelper.getBoundKeyOf(km));
        heldClick = km;
    }

    /** Начало тика: при Free Look подставляем зафиксированный курс, чтобы движение шло по нему. */
    private static void start(Minecraft mc) {
        var p = mc.player;
        if (p == null) { flActive = false; return; }
        boolean want = Modules.on("freelook") && mc.screen == null && down(Modules.key(Modules.get("freelook")));
        if (want && !flActive) { flActive = true; lockYaw = p.getYRot(); lockPitch = p.getXRot(); }
        if (!want && flActive) {
            flActive = false;
            if (Modules.b("freelook", "snap")) { p.setYRot(lockYaw); p.setXRot(lockPitch); p.yRotO = lockYaw; p.xRotO = lockPitch; }
            return;
        }
        if (flActive) { camYaw = p.getYRot(); camPitch = p.getXRot(); p.setYRot(lockYaw); p.setXRot(lockPitch); }
    }

    private static void end(Minecraft mc) {
        var p = mc.player;
        if (flActive && p != null) { p.setYRot(camYaw); p.setXRot(camPitch); p.yRotO = camYaw; p.xRotO = camPitch; }

        tick++;
        if (mc.screen instanceof TitleScreen) mc.setScreen(new dev.astra.ui.MainMenu());
        while (Astra.menu.consumeClick()) mc.setScreen(new Gui(null));
        var srv = mc.getCurrentServer();
        server = srv != null ? srv.ip : "";
        DiscordRpc.where = mc.level == null ? "В главном меню" : mc.getSingleplayerServer() != null ? "Одиночная игра" : "На сервере";
        if (Modules.on("autorespawn") && mc.screen instanceof DeathScreen && p != null) p.respawn();
        if (p == null || mc.level == null) { zooming = false; gaveVision = false; heldClick = null; return; }

        String name = p.getName().getString();
        if (!name.equals(Config.get.lastName)) { Config.get.lastName = name; Config.save(); }

        // бинды: переключение или действие
        for (Module m : Modules.ALL) {
            if (m.hold || m.always) continue;
            int k = Modules.key(m);
            boolean d = down(k), was = keyState.getOrDefault(m.id, false);
            keyState.put(m.id, d);
            if (d && !was && mc.screen == null) {
                if (m.press != null) { m.press.run(); continue; }
                if (!Config.get.enabled.remove(m.id)) Config.get.enabled.add(m.id);
                toggleMessage(m, Config.get.enabled.contains(m.id));
            }
        }

        // Zoom (плавный, колёсико меняет уровень)
        zoomHeld = Modules.on("zoom") && mc.screen == null && down(Modules.key(Modules.get("zoom")));
        if (zoomHeld && !zooming) { savedFov = mc.options.fov().get(); curFov = savedFov; zooming = true; }
        if (zooming) {
            double tgt = zoomHeld ? Modules.i("zoom", "fov") : savedFov;
            curFov = Modules.b("zoom", "smooth") ? curFov + (tgt - curFov) * 0.4 : tgt;
            mc.options.fov().set((int) Math.round(curFov));
            if (!zoomHeld && Math.abs(curFov - savedFov) < 0.7) { mc.options.fov().set(savedFov); zooming = false; Config.save(); }
        }
        if (mc.hitResult instanceof EntityHitResult eh && eh.getEntity() instanceof LivingEntity le) markTarget(le);

        // Fullbright
        if (Modules.on("fullbright")) {
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false, false));
            gaveVision = true;
        } else if (gaveVision) { p.removeEffect(MobEffects.NIGHT_VISION); gaveVision = false; }

        // Погода
        if (Modules.on("weather")) {
            int mode = Modules.i("weather", "mode");
            mc.level.setRainLevel(mode == 0 ? 0f : 1f);
            mc.level.setThunderLevel(mode == 2 ? 1f : 0f);
        }

        // Утилиты
        if (Modules.on("sprint") && mc.screen == null && mc.options.keyUp.isDown()) mc.options.keySprint.setDown(true);
        clicker(mc, Modules.on("autoclick"));
        String cmd = Modules.s("autocmd", "cmd").trim();
        if (Modules.on("autocmd") && !cmd.isEmpty() && ++cmdTicks >= Modules.i("autocmd", "sec") * 20) {
            cmdTicks = 0;
            p.connection.sendCommand(cmd.startsWith("/") ? cmd.substring(1) : cmd);
        }
        if (Modules.on("antiafk") && ++afkTicks >= Modules.i("antiafk", "sec") * 20) {
            afkTicks = 0;
            p.setYRot(p.getYRot() + (tick % 2 == 0 ? 2f : -2f));
        }

        // Визуальные эффекты (частицы ASTRA со своими текстурами)
        double x = p.getX(), y = p.getY(), z = p.getZ();
        double dx = x - lx, dy = y - ly, dz = z - lz;
        lx = x; ly = y; lz = z;
        var lvl = mc.level;
        if (Modules.on("trail") && dx * dx + dz * dz > 0.003) {
            int where = Modules.i("trail", "where");
            double h = p.getBbHeight();
            if (where == 0 || where == 3) lvl.addParticle(particle("trail"), x, y + h, z, 0, 0, 0);
            if (where == 1 || where == 3) lvl.addParticle(particle("trail"), x, y + h / 2, z, 0, 0, 0);
            if (where == 2 || where == 3) lvl.addParticle(particle("trail"), x, y + 0.1, z, 0, 0, 0);
        }
        if (Modules.on("halo")) {
            double r = Modules.i("halo", "radius") / 100.0, a = p.tickCount * 0.25;
            for (int i = 0; i < 3; i++) {
                double t = a + i * 2.094;
                lvl.addParticle(particle("halo"), x + Math.cos(t) * r, y + p.getBbHeight() + 0.25, z + Math.sin(t) * r, 0, 0, 0);
            }
        }
        if (Modules.on("particles")) {
            int n = Modules.i("particles", "count");
            double radius = Modules.i("particles", "radius");
            for (int i = 0; i < n; i++) {
                double t = Math.random() * Math.PI * 2, d = 3 + Math.random() * Math.max(1, radius - 3);
                lvl.addParticle(particle("particles"), x + Math.cos(t) * d, y - 2 + Math.random() * 10, z + Math.sin(t) * d,
                        (Math.random() - 0.5) * 0.04, (Math.random() - 0.5) * 0.02, (Math.random() - 0.5) * 0.04);
            }
        }
        if (Modules.on("targetesp")) {
            if (Modules.i("targetesp", "mode") == 0) {
                LivingEntity t = currentTarget();
                if (t != null) esp(lvl, t);
            } else {
                for (var o : lvl.players()) if (o != p && p.distanceTo(o) < 32) esp(lvl, o);
            }
        }
        boolean jumping = dy > 0.3;
        if (Modules.on("jump") && jumping && !wasJumping) {
            int n = Modules.i("jump", "count");
            for (int i = 0; i < n; i++) {
                double t = Math.PI * 2 * i / n;
                lvl.addParticle(particle("jump"), x, y + 0.05, z, Math.cos(t) * 0.12, 0, Math.sin(t) * 0.12);
            }
        }
        wasJumping = jumping;
    }
}

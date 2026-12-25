package dev.astra;

import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.List;

public class Modules {
    public static final List<Module> ALL = new ArrayList<>();
    public static final String[] CATS = {"HUD", "Визуалы", "Утилиты", "Клиент"};
    public static final String[] COLORS = {"Тема", "Голубой", "Фиолетовый", "Мятный", "Розовый", "Жёлтый", "Белый", "Радуга"};
    public static final String[] THEMES = {"Голубой", "Фиолетовый", "Мятный", "Розовый", "Жёлтый", "Белый", "Радуга"};
    public static final String[] PARTS = {"Звёзды", "Сердца", "Снежинки", "Искры", "Круги"};

    private static Module add(Module m) { ALL.add(m); return m; }
    private static Module hud(String id, String name) { return add(new Module(id, name, 0, -1, false)).bool("bg", "Фон", true).pick("color", "Цвет", 0, COLORS); }
    private static Module vis(String id, String name) { return add(new Module(id, name, 1, -1, false)); }
    private static Module util(String id, String name) { return add(new Module(id, name, 2, -1, false)); }
    private static Module shape(String id, String name, int fill, int line) {
        return vis(id, name).pick("color", "Цвет", 0, COLORS).bool("fill", "Заливка", true).num("alpha", "Прозрачность заливки, %", fill, 5, 100)
                .bool("outline", "Контур", true).num("line", "Толщина контура", line, 1, 8);
    }

    static {
        hud("watermark", "Водяной знак");
        hud("fps", "FPS");
        hud("coords", "Координаты").bool("dec", "Десятые доли", false);
        hud("direction", "Направление");
        hud("cps", "CPS");
        hud("ping", "Пинг");
        hud("speed", "Скорость");
        hud("clock", "Часы").bool("sec", "Секунды", false);
        hud("playtime", "Время сессии");
        hud("server", "Сервер");
        hud("keys", "Клавиши").bool("mouse", "Кнопки мыши", true);
        hud("armor", "Броня").bool("dur", "Прочность", true);
        hud("effects", "Активные эффекты").bool("timer", "Таймер", true);
        hud("nearby", "Игроки рядом").bool("heads", "Головы игроков", true).num("radius", "Радиус", 48, 8, 128).num("max", "Максимум", 5, 1, 8).bool("hp", "Здоровье", true).bool("dist", "Дистанция", true);
        hud("targethud", "TargetHUD").bool("head", "Голова", true).bool("dist", "Дистанция", true);
        hud("itemcounter", "Item Counter").bool("totem", "Тотемы", true).bool("pearl", "Эндер-жемчуг", true).bool("apple", "Золотые яблоки", true).bool("xp", "Пузырьки опыта", false).bool("crystal", "Кристаллы", false);
        hud("combo", "Combo / Reach").bool("reach", "Показывать дистанцию удара", true);
        hud("inventory", "Инвентарь");

        add(new Module("crosshair", "Custom Crosshair", 1, -1, false)).pick("style", "Стиль", 0, "Крест", "Точка", "Рамка", "Свой рисунок").num("size", "Размер", 4, 2, 12).num("gap", "Зазор", 2, 0, 8)
                .num("scale", "Масштаб рисунка", 1, 1, 4).pick("color", "Цвет", 0, COLORS).act("Нарисовать прицел", Features::openCrosshairEditor);
        add(new Module("zoom", "Zoom", 1, GLFW.GLFW_KEY_C, true)).num("fov", "FOV при зуме", 30, 30, 90).bool("smooth", "Плавность", true).bool("scroll", "Колёсико меняет зум", true);
        vis("fullbright", "Fullbright");
        vis("aspect", "Aspect Ratio (Rescale)").pick("mode", "Режим", 0, "Растяжение", "Рамки").pick("ratio", "Формат", 0, "4:3", "5:4", "1:1", "16:10", "21:9", "Свой").num("custom", "Свой формат, x100", 133, 50, 300);
        shape("blockoverlay", "Block Overlay", 25, 3).pick("effect", "Эффект", 0, "Нет", "Пульс", "Радуга", "Градиент", "Волна");
        shape("hitbox", "HitBox Customizer", 20, 2).bool("players", "Только игроки", false);
        vis("hitbubble", "Hit Bubble").pick("particle", "Частицы", 4, PARTS).num("count", "Количество", 24, 5, 80);
        vis("targetesp", "Target ESP").pick("mode", "Кто", 0, "Моя цель", "Все игроки рядом").pick("effect", "Эффект", 0, "Кольцо", "Спираль", "Столб", "Вихрь", "Корона", "Орбиты").pick("particle", "Частицы", 3, PARTS).num("radius", "Радиус, %", 60, 30, 150);
        vis("trail", "Trails").pick("particle", "Частицы", 0, PARTS).pick("where", "Где", 3, "Сверху", "Посередине", "Снизу", "Везде");
        vis("jump", "Круг прыжка").pick("particle", "Частицы", 4, PARTS).num("count", "Количество", 32, 8, 64);
        vis("halo", "Нимб").pick("particle", "Частицы", 0, PARTS).num("radius", "Радиус, %", 45, 20, 90);
        vis("particles", "Particles").pick("particle", "Частицы", 2, PARTS).num("radius", "Радиус, блоки", 24, 5, 32).num("count", "Количество в тик", 4, 1, 20);
        vis("weather", "Погода").pick("mode", "Режим", 0, "Ясно", "Дождь", "Гроза");
        vis("animations", "Animations").pick("style", "Стиль", 0, "Масштаб + появление", "Сдвиг снизу", "Только появление").num("time", "Длительность, мс", 220, 100, 600)
                .bool("inv", "Инвентарь и контейнеры", true).bool("client", "Меню клиента", true).bool("menu", "Главное меню и выход", true).bool("other", "Остальные экраны", false);
        vis("lowhp", "Low HP Vignette").num("hp", "Порог, HP", 6, 2, 10);

        util("sprint", "Авто-спринт");
        util("autoclick", "Auto Clicker").pick("mode", "Режим", 0, "Постоянно", "Пока зажата кнопка").pick("button", "Кнопка", 0, "ЛКМ", "ПКМ").num("cps", "Кликов в секунду", 8, 1, 15);
        util("autorespawn", "Auto Respawn");
        add(new Module("elytraswap", "Elytra Swap", 2, GLFW.GLFW_KEY_G, false).press(Features::swapElytra));
        util("autocmd", "Авто-команда").text("cmd", "Команда", "").num("sec", "Раз в, сек", 60, 10, 300);
        util("antiafk", "Анти-AFK").num("sec", "Раз в, сек", 25, 5, 120);
        add(new Module("freelook", "Free Look", 2, GLFW.GLFW_KEY_LEFT_ALT, true)).bool("snap", "Вернуть камеру", true);
        util("itemscroller", "Item Scroller").pick("mode", "Колесо переносит", 0, "Один предмет", "Весь стак");
        util("streamer", "Streamer Mode").text("alias", "Новое имя", "Protected").bool("name", "Скрывать ник", true).bool("coords", "Скрывать координаты", true).bool("server", "Скрывать сервер и IP", true);
        util("chattime", "Время в чате").bool("sec", "Секунды", false);
        util("optimize", "Оптимизация").num("dist", "Дальность прорисовки", 8, 4, 16).bool("shadows", "Выкл. тени", true).bool("vsync", "Выкл. VSync", true).act("Применить сейчас", Features::applyOptimize);

        add(new Module("interface", "Интерфейс", 3, -1, false)).always()
                .pick("theme", "Тема", 0, THEMES).pick("grid", "Сетка HUD, px", 1, "4", "8", "16").bool("snap", "Привязка к сетке", true).bool("stick", "Прилипание HUD друг к другу", true)
                .bool("notify", "Уведомления о модулях", true).text("nick", "Ник в HUD", "").act("Редактор HUD", Features::openEditor);
        add(new Module("discord", "Статус Discord", 3, -1, false)).bool("ip", "Показывать сервер", true).bool("nick", "Показывать ник", true);
    }

    public static Module get(String id) { for (Module m : ALL) if (m.id.equals(id)) return m; return null; }
    public static boolean on(String id) { Module m = get(id); return m != null && (m.always || m.press != null || Config.get.enabled.contains(id)); }

    public static String s(String id, String key) {
        String v = Config.get.vals.get(id + "." + key);
        if (v != null) return v;
        Module m = get(id);
        if (m != null) for (Module.Setting st : m.settings) if (st.key.equals(key)) return st.def;
        return "";
    }
    public static int i(String id, String key) { try { return Integer.parseInt(s(id, key)); } catch (Exception e) { return 0; } }
    public static boolean b(String id, String key) { return s(id, key).equals("true"); }
    public static int key(Module m) { Integer k = Config.get.keys.get(m.id); return k != null ? k : m.defKey; }
}

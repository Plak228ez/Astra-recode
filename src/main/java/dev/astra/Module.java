package dev.astra;

import java.util.ArrayList;
import java.util.List;

public class Module {
    public enum T { BOOL, INT, CYCLE, ACTION, TEXT }

    public static class Setting {
        public final T type; public final String key, label, def; public final int min, max; public final String[] opts; public Runnable action;
        Setting(T t, String k, String l, String d, int mn, int mx, String[] o) { type = t; key = k; label = l; def = d; min = mn; max = mx; opts = o; }
    }

    public final String id, name; public final int cat, defKey; public final boolean hold;
    public boolean always;
    public Runnable press;
    public final List<Setting> settings = new ArrayList<>();

    public Module(String id, String name, int cat, int defKey, boolean hold) { this.id = id; this.name = name; this.cat = cat; this.defKey = defKey; this.hold = hold; }

    public Module bool(String k, String l, boolean d) { settings.add(new Setting(T.BOOL, k, l, String.valueOf(d), 0, 1, null)); return this; }
    public Module num(String k, String l, int d, int mn, int mx) { settings.add(new Setting(T.INT, k, l, String.valueOf(d), mn, mx, null)); return this; }
    public Module pick(String k, String l, int d, String... o) { settings.add(new Setting(T.CYCLE, k, l, String.valueOf(d), 0, o.length - 1, o)); return this; }
    public Module text(String k, String l, String d) { settings.add(new Setting(T.TEXT, k, l, d, 0, 0, null)); return this; }
    public Module act(String l, Runnable r) { Setting s = new Setting(T.ACTION, "act", l, "", 0, 0, null); s.action = r; settings.add(s); return this; }
    public Module press(Runnable r) { press = r; return this; }
    public Module always() { always = true; return this; }
}

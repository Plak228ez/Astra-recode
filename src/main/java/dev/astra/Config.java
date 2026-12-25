package dev.astra;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class Config {
    public static Config get = new Config();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("astra3.json");
    private static final int[] PALETTE = {0xFF3DB8FF, 0xFF8A7CFF, 0xFF4CE0A0, 0xFFFF6B8A, 0xFFFFC857, 0xFFFFFFFF};

    public Set<String> enabled = new HashSet<>(Arrays.asList("watermark", "fps", "coords", "keys", "effects", "zoom", "discord"));
    public Map<String, Integer> keys = new HashMap<>();
    public Map<String, String> vals = new HashMap<>();
    public Map<String, int[]> pos = new HashMap<>();
    public String lastName = "";
    public String discordAppId = "1584639224760504333";

    public static int palette(int i) {
        if (i >= PALETTE.length) return 0xFF000000 | java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 4000) / 4000f, 0.55f, 1f);
        return PALETTE[Math.max(0, i)];
    }
    public static int accent() { return palette(Modules.i("interface", "theme")); }
    public static int color(String id) { int c = Modules.i(id, "color"); return c == 0 ? accent() : palette(c - 1); }
    public static int grid() { return new int[]{4, 8, 16}[Math.max(0, Math.min(2, Modules.i("interface", "grid")))]; }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
                if (c != null) {
                    get = c;
                    if (get.enabled == null) get.enabled = new HashSet<>();
                    if (get.keys == null) get.keys = new HashMap<>();
                    if (get.vals == null) get.vals = new HashMap<>();
                    if (get.pos == null) get.pos = new HashMap<>();
                    if (get.discordAppId == null || get.discordAppId.isBlank()) get.discordAppId = "1584639224760504333";
                }
            }
        } catch (Exception e) { System.err.println("[ASTRA] config: " + e); }
    }

    public static void save() {
        try { Files.writeString(FILE, new GsonBuilder().setPrettyPrinting().create().toJson(get)); }
        catch (Exception e) { System.err.println("[ASTRA] config: " + e); }
    }
}

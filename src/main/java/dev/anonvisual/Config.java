package dev.anonvisual;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("anonvisual.json");

    public boolean fps = true;
    public boolean coords = true;
    public boolean armor = true;
    public boolean effects = true;
    public boolean crosshair = true;
    public boolean hitParticles = true;
    public boolean trail = false;
    public boolean blockOutline = true;
    public boolean ping = false;
    public boolean clock = false;
    public boolean speed = false;
    public boolean direction = false;
    public boolean keys = false;
    public boolean cps = false;
    public boolean jumpRing = false;
    public boolean aura = false;
    public boolean mouse = false;
    public boolean item = false;
    public boolean watermark = false;
    public boolean vignette = false;
    public boolean lowHealth = false;
    public boolean durability = false;
    public boolean sky = false;
    public boolean clouds = false;
    public boolean stars = false;
    public boolean dayTime = false;
    public boolean targetHud = false;
    public boolean hitCounter = false;
    public boolean deathMarker = false;
    public boolean hotbar = true;
    public boolean hotbarAnim = true;
    public boolean optimization = false;
    // что было применено и прежние значения настроек игры
    public String optimizationState = "";
    public Map<String, String[]> optimizationBackup = new HashMap<>();
    public boolean lightTheme = false;
    public boolean island = true;
    public boolean hands = false;
    // дополнительные функции: id -> включена
    public Map<String, Boolean> extras = new HashMap<>();
    // свои клавиши: id функции -> клавиша
    public Map<String, String> binds = new HashMap<>();
    public List<Waypoint> waypoints = new ArrayList<>();
    // команда или сообщение для функции Auto Command
    public String autoCommand = "";
    /** Кастомизация меню: цвет, обои (0 лучи, 1 сетка, 2 аврора, 3 картинка) и имя файла картинки. */
    public int menuColor = 0x8B5CFF;
    public int menuWallpaper = 0;
    /** Стиль кнопок меню: 0 Liquid Glass, 1 iOS. */
    public int menuButtons = 0;
    public String menuImage = "";
    // какая из встроенных FHD-заставок выбрана в режиме «FHD»
    public int menuArt = 0;
    public java.util.List<String> friends = new java.util.ArrayList<>();
    public int accent = 0;
    // цвета, выбранные в палитре
    public int customAccent = 0x8B7CFF;
    public Map<String, Integer> customColors = new HashMap<>();
    // значения настроек функций
    public Map<String, Float> values = new HashMap<>();

    // позиции элементов HUD, которые игрок передвинул
    public Map<String, int[]> positions = new HashMap<>();
    // размеры блоков HUD: 1.0 = обычный
    public Map<String, Float> scales = new HashMap<>();

    public float scale(String id) {
        Float saved = scales.get(id);
        if (saved == null || !Float.isFinite(saved)) return 1f;
        return Math.max(0.5f, Math.min(2.5f, saved));
    }

    public void setScale(String id, float scale) {
        scales.put(id, Math.max(0.5f, Math.min(2.5f, scale)));
    }

    public int[] position(String id) {
        int[] saved = positions.get(id);
        if (saved != null && saved.length == 2) return saved;
        // блок "Инфо" стоит у правого края, чтобы меню его не закрывало
        int right = MinecraftClient.getInstance().getWindow().getScaledWidth() - 100;
        return switch (id) {
            case "fps" -> new int[]{6, 6};
            case "coords" -> new int[]{6, 28};
            case "armor" -> new int[]{6, 50};
            case "effects" -> new int[]{6, 80};
            case "ping" -> new int[]{right, 6};
            case "clock" -> new int[]{right, 28};
            case "speed" -> new int[]{right, 50};
            case "direction" -> new int[]{right, 72};
            case "keys" -> new int[]{6, 140};
            case "cps" -> new int[]{6, 218};
            case "mouse" -> new int[]{6, 240};
            case "watermark" -> new int[]{right, 94};
            case "item" -> new int[]{right, 116};
            case "targetHud" -> new int[]{right - 40, 150};
            case "hitCounter" -> new int[]{right, 196};
            case "deathMarker" -> new int[]{right - 40, 220};
            case "memory" -> new int[]{110, 6};
            case "biome" -> new int[]{110, 28};
            case "gameTime" -> new int[]{110, 50};
            case "session" -> new int[]{110, 72};
            case "light" -> new int[]{110, 94};
            case "server" -> new int[]{110, 116};
            case "xp" -> new int[]{110, 138};
            case "betterNear" -> new int[]{110, 190};
            case "supplies" -> new int[]{110, 160};
            case "cooldowns" -> new int[]{290, 40};
            case "reach" -> new int[]{220, 128};
            case "freeSlots" -> new int[]{220, 40};
            case "netherCoords" -> new int[]{220, 62};
            case "dayCycle" -> new int[]{220, 84};
            case "saturation" -> new int[]{220, 106};
            case "elytraHud" -> new int[]{220, 160};
            case "pickupLog" -> new int[]{right - 20,
                    MinecraftClient.getInstance().getWindow().getScaledHeight() - 100};
            default -> new int[]{6, 6};
        };
    }

    public void resetHud() {
        positions.clear();
        scales.clear();
    }

    public static final int[] ACCENTS = {0x8B7CFF, 0x4FC3FF, 0xFF6FB5, 0x5CF2B0, 0xFFB45C};

    public int accentColor() {
        if (accent == ACCENTS.length) return customAccent & 0xFFFFFF; // свой цвет из палитры
        return ACCENTS[Math.floorMod(accent, ACCENTS.length)];
    }

    public static Config load() {
        try {
            if (Files.exists(FILE)) {
                Config c = GSON.fromJson(Files.readString(FILE), Config.class);
                if (c != null) {
                    if (c.optimizationState == null) c.optimizationState = "";
                    if (c.optimizationBackup == null) c.optimizationBackup = new HashMap<>();
                    if (c.values == null) c.values = new HashMap<>();
                    if (c.waypoints == null) c.waypoints = new ArrayList<>();
                    if (c.extras == null) c.extras = new HashMap<>();
                    if (c.binds == null) c.binds = new HashMap<>();
                    if (c.scales == null) c.scales = new HashMap<>();
                    if (c.positions == null) c.positions = new HashMap<>();
                    if (c.customColors == null) c.customColors = new HashMap<>();
                    c.migrateSkyColor();
                    return c;
                }
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[AnonVisual] не удалось прочитать настройки: " + e.getMessage());
        }
        return new Config();
    }

    /** Переносит свой цвет неба из старых ползунков RGB в палитру. */
    private void migrateSkyColor() {
        if (!values.containsKey("sky.red") && !values.containsKey("sky.green")
                && !values.containsKey("sky.blue")) return;
        int r = Math.round(values.getOrDefault("sky.red", 90f));
        int g = Math.round(values.getOrDefault("sky.green", 60f));
        int b = Math.round(values.getOrDefault("sky.blue", 160f));
        customColors.putIfAbsent("sky", r << 16 | g << 8 | b);
        values.remove("sky.red");
        values.remove("sky.green");
        values.remove("sky.blue");
    }

    public void save() {
        try {
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[AnonVisual] не удалось сохранить настройки: " + e.getMessage());
        }
    }
}

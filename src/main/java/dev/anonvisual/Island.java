package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Плашка в самом верху экрана: название визуала и настоящее время. Из неё открывается меню. */
public final class Island {
    public static final int Y = 4;
    public static final int H = 18;
    public static final String NAME = "AnonVisual";

    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter LONG = DateTimeFormatter.ofPattern("HH:mm:ss");

    private Island() {}

    /** Время берётся с часов компьютера. */
    public static String time() {
        return LocalTime.now().format(Settings.on("island.seconds") ? LONG : SHORT);
    }

    /** Части плашки слева направо; зависят от выбранного вида. */
    private static List<String> parts() {
        int view = Settings.getInt("island.view");
        List<String> parts = new ArrayList<>();
        if (view == 0) parts.add(NAME);
        parts.add(time());
        if (view >= 2) parts.add(FpsCounter.fps() + " FPS");
        if (view == 3) {
            int ms = ping();
            if (ms >= 0) parts.add(ms + " мс");
        }
        return parts;
    }

    private static int ping() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.getNetworkHandler() == null) return -1;
        PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        return entry == null ? -1 : entry.getLatency();
    }

    /** Ширина части; цифры считаются как нули, чтобы плашка не дёргалась. */
    private static int partWidth(TextRenderer font, String part) {
        return font.getWidth(part.replaceAll("[0-9]", "0"));
    }

    public static int width(TextRenderer font) {
        List<String> parts = parts();
        int width = 18 + 9 + 15 * (parts.size() - 1);
        for (String part : parts) width += partWidth(font, part);
        return width;
    }

    /** Плашка на игровом экране. Пока открыто меню, её рисует само меню. */
    static void render(DrawContext context, MinecraftClient mc) {
        if (!AnonVisual.config.island || mc.currentScreen instanceof MenuScreen) return;
        int w = width(mc.textRenderer);
        int x = (context.getScaledWindowWidth() - w) / 2;
        Glass.capture(context);
        Glass.hud(context, x, Y, w, H, H / 2f, Settings.color("island"), 0.1f, 0.28f);
        content(context, mc.textRenderer, x, Y, w, 1f);
    }

    /** Точка, название, разделитель и время. */
    static void content(DrawContext context, TextRenderer font, int x, int y, int w, float alpha) {
        int a = Math.round(IslandAnim.clamp(alpha) * 255);
        if (a < 8) return; // почти прозрачный текст Minecraft рисует непрозрачным
        int accent = Settings.color("island");
        // точка мягко "дышит"
        float pulse = Settings.on("island.pulse")
                ? 0.75f + 0.25f * (float) Math.sin(System.currentTimeMillis() % 2400 / 2400.0 * Math.PI * 2)
                : 1f;
        Glass.fill(context, x + 8, y + 6.5f, 5, 5, 2.5f, accent, alpha * pulse);
        List<String> parts = parts();
        int left = x + 18;
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                Glass.fill(context, left + 7, y + 5, 1, 8, 0.5f, Theme.overlay(), 0.4f * alpha);
                left += 15;
            }
            context.drawText(font, parts.get(i), left, y + 5, a << 24 | Theme.text(), false);
            left += partWidth(font, parts.get(i));
        }
    }
}

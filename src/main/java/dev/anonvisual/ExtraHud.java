package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.LightType;

import java.util.List;

/** Отрисовка дополнительных блоков HUD и эффектов экрана. */
public final class ExtraHud {
    private static final long START = System.currentTimeMillis();
    private static final String[] SIDES = {"Ю", "ЮЗ", "З", "СЗ", "С", "СВ", "В", "ЮВ"};
    private static final Item[] SUPPLIES = {
            Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.ARROW};

    private ExtraHud() {}

    private static void block(DrawContext context, String id, Runnable draw) {
        Hud.element(context, id, Extras.on(id), draw);
    }

    public static void render(DrawContext context, MinecraftClient mc) {
        block(context, "memory", () -> {
            Runtime r = Runtime.getRuntime();
            long used = (r.totalMemory() - r.freeMemory()) >> 20;
            long max = r.maxMemory() >> 20;
            Hud.label(context, "memory", Settings.on("memory.percent")
                    ? "ОЗУ " + used * 100 / Math.max(1, max) + "%" : "ОЗУ " + used + " / " + max + " МБ");
        });
        block(context, "biome", () -> mc.world.getBiome(mc.player.getBlockPos()).getKey().ifPresent(key -> {
            Identifier id = key.getValue();
            String name = Text.translatable("biome." + id.getNamespace() + "." + id.getPath()).getString();
            Hud.label(context, "biome", Settings.on("biome.title") ? "Биом: " + name : name);
        }));
        block(context, "gameTime", () -> {
            long time = mc.world.getTimeOfDay();
            long ticks = (time + 6000) % 24000; // 0 тиков = 6:00
            String text = String.format("%02d:%02d", ticks / 1000, ticks % 1000 * 60 / 1000);
            if (Settings.on("gameTime.day")) text = "День " + (time / 24000 + 1) + "  " + text;
            Hud.label(context, "gameTime", text);
        });
        block(context, "session", () -> {
            long s = (System.currentTimeMillis() - START) / 1000;
            Hud.label(context, "session", Settings.on("session.seconds")
                    ? String.format("В игре %d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
                    : String.format("В игре %d:%02d", s / 3600, s / 60 % 60));
        });
        block(context, "light", () -> {
            int level = mc.world.getLightLevel(LightType.BLOCK, mc.player.getBlockPos());
            Hud.label(context, "light", Settings.on("light.max") ? "Свет " + level + " / 15" : "Свет " + level);
        });
        block(context, "server", () -> {
            ServerInfo info = mc.getCurrentServerEntry();
            // адрес не показываем: он мог бы попасть на скриншот или запись
            String name = info == null ? "Локальный мир" : mc.textRenderer.trimToWidth(info.name, 120);
            Hud.label(context, "server", Settings.on("server.title") ? "Сервер: " + name : name);
        });
        block(context, "xp", () -> {
            String text = "Уровень " + mc.player.experienceLevel;
            if (Settings.on("xp.percent")) text += "  " + Math.round(mc.player.experienceProgress * 100) + "%";
            Hud.label(context, "xp", text);
        });
        block(context, "supplies", () -> supplies(context, mc));
        block(context, "statusBars", () -> statusBars(context, mc));
        block(context, "compass", () -> compass(context, mc));
        block(context, "moduleList", () -> moduleList(context, mc));
        Qol.hud(context, mc);
        Utility.hud(context, mc);
        block(context, "reach", () -> CombatHud.reach(context));
    }

    private static void supplies(DrawContext context, MinecraftClient mc) {
        int[] p = AnonVisual.config.position("supplies");
        boolean empty = Settings.on("supplies.empty");
        int shown = 0;
        int[] counts = new int[SUPPLIES.length];
        for (int i = 0; i < SUPPLIES.length; i++) {
            counts[i] = mc.player.getInventory().count(SUPPLIES[i]);
            if (counts[i] > 0 || empty) shown++;
        }
        if (shown == 0) return;
        Hud.panel(context, "supplies", p[0], p[1], shown * 24 + 6, 30);
        int x = p[0] + 7;
        for (int i = 0; i < SUPPLIES.length; i++) {
            if (counts[i] == 0 && !empty) continue;
            context.drawItem(new ItemStack(SUPPLIES[i]), x, p[1] + 3);
            String count = String.valueOf(counts[i]);
            Hud.text(context, "supplies", count, x + (16 - mc.textRenderer.getWidth(count)) / 2, p[1] + 20);
            x += 24;
        }
    }

    private static void statusBars(DrawContext context, MinecraftClient mc) {
        int[] p = AnonVisual.config.position("statusBars");
        Hud.panel(context, "statusBars", p[0], p[1], 120, 34);
        float health = mc.player.getHealth() / Math.max(1f, mc.player.getMaxHealth());
        bar(context, mc, p[0] + 8, p[1] + 6, "HP", health, 0xFF5C6C,
                String.valueOf((int) Math.ceil(mc.player.getHealth())));
        int food = mc.player.getHungerManager().getFoodLevel();
        bar(context, mc, p[0] + 8, p[1] + 19, "Еда", food / 20f, 0xFFA94D, String.valueOf(food));
    }

    private static void bar(DrawContext context, MinecraftClient mc, int x, int y, String name,
                            float part, int color, String value) {
        Hud.text(context, "statusBars", name, x, y);
        Glass.fill(context, x + 22, y + 2, 60, 5, 2.5f, Theme.overlay(), 0.2f);
        float k = Math.max(0, Math.min(1, part));
        if (k > 0) Glass.fill(context, x + 22, y + 2, 60 * k, 5, 2.5f, color, 1f);
        if (Settings.on("statusBars.numbers")) Hud.text(context, "statusBars", value, x + 88, y);
    }

    private static void compass(DrawContext context, MinecraftClient mc) {
        int[] p = AnonVisual.config.position("compass");
        Hud.panel(context, "compass", p[0], p[1], 180, 22);
        float yaw = (mc.player.getYaw() % 360 + 360) % 360;
        int center = p[0] + 90;
        for (int i = 0; i < SIDES.length; i++) {
            float rel = ((i * 45 - yaw) % 360 + 540) % 360 - 180; // от -180 до 180
            if (Math.abs(rel) > 80) continue;
            int x = center + Math.round(rel);
            Hud.text(context, "compass", SIDES[i], x - mc.textRenderer.getWidth(SIDES[i]) / 2, p[1] + 5);
        }
        Glass.fill(context, center - 1, p[1] + 16, 2, 4, 1, Settings.color("compass"), 1f);
        if (Settings.on("compass.degrees")) {
            // градусы под лентой
            String deg = Math.round(yaw) % 360 + "°";
            Hud.text(context, "compass", deg, center - mc.textRenderer.getWidth(deg) / 2, p[1] + 25);
        }
    }

    private static void moduleList(DrawContext context, MinecraftClient mc) {
        List<String> names = MenuScreen.enabledNames();
        if (names.isEmpty()) return;
        int limit = Settings.getInt("moduleList.limit");
        int rows = Math.min(limit, names.size());
        int width = 70;
        for (int i = 0; i < rows; i++) width = Math.max(width, mc.textRenderer.getWidth(names.get(i)) + 16);
        boolean more = names.size() > rows;
        int[] p = AnonVisual.config.position("moduleList");
        Hud.panel(context, "moduleList", p[0], p[1], width, (rows + (more ? 1 : 0)) * 11 + 8);
        for (int i = 0; i < rows; i++) {
            Hud.text(context, "moduleList", names.get(i), p[0] + 8, p[1] + 5 + i * 11);
        }
        if (more) Hud.text(context, "moduleList", "ещё " + (names.size() - rows), p[0] + 8, p[1] + 5 + rows * 11);
    }

    /** Эффекты поверх всего экрана. Вызываются до отрисовки HUD. */
    public static void overlays(DrawContext context, MinecraftClient mc) {
        int w = context.getScaledWindowWidth();
        int h = context.getScaledWindowHeight();
        if (Extras.on("colorFilter")) {
            int alpha = Math.round(Settings.get("colorFilter.strength") * 255);
            context.fill(0, 0, w, h, alpha << 24 | Settings.color("colorFilter"));
        }
        if (Extras.on("damageFlash") && mc.player.hurtTime > 0) {
            float k = Math.min(1f, mc.player.hurtTime / 10f);
            Hud.edges(context, w, h, Settings.getInt("damageFlash.size"), Settings.color("damageFlash"),
                    Settings.get("damageFlash.strength") * k);
        }
        if (Extras.on("cinema")) {
            int size = Settings.getInt("cinema.size");
            context.fill(0, 0, w, size, 0xFF000000);
            context.fill(0, h - size, w, h, 0xFF000000);
        }
        long since = System.currentTimeMillis() - ExtraEffects.lastHit;
        if (Extras.on("hitMarker") && since < 250 && mc.options.getPerspective().isFirstPerson()) {
            int color = Math.round(255 * (1 - since / 250f));
            if (color < 8) return;
            int argb = color << 24 | Settings.color("hitMarker");
            int size = Settings.getInt("hitMarker.size");
            for (int[] pixel : Shapes.marker(Settings.getInt("hitMarker.view"), size)) {
                int x = w / 2 + pixel[0];
                int y = h / 2 + pixel[1];
                context.fill(x, y, x + 1, y + 1, argb);
            }
        }
    }
}

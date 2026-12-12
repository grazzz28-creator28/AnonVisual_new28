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
        block(context, "betterNear", () -> betterNear(context, mc));
        Qol.hud(context, mc);
        Utility.hud(context, mc);
        block(context, "reach", () -> CombatHud.reach(context));
    }

    private static void betterNear(DrawContext context, MinecraftClient mc) {
        int[] p = AnonVisual.config.position("betterNear");
        double radius = Settings.get("betterNear.radius");
        int limit = Math.max(1, Math.round(Settings.get("betterNear.limit")));
        boolean health = Settings.on("betterNear.health");
        java.util.List<net.minecraft.entity.player.PlayerEntity> list = new java.util.ArrayList<>();
        for (net.minecraft.entity.player.PlayerEntity other : mc.world.getPlayers()) {
            if (other == mc.player || other.isSpectator() || other.isInvisible()) continue;
            if (other.distanceTo(mc.player) <= radius) list.add(other);
        }
        list.sort(java.util.Comparator.comparingDouble(o -> o.distanceTo(mc.player)));
        int rows = Math.min(limit, list.size());
        String title = "Рядом: " + list.size();
        int w = mc.textRenderer.getWidth(title);
        String[] lines = new String[rows];
        for (int i = 0; i < rows; i++) {
            net.minecraft.entity.player.PlayerEntity o = list.get(i);
            String s = o.getName().getString() + "  " + Math.round(o.distanceTo(mc.player)) + "м";
            if (health) s += "  " + Math.round(o.getHealth() / 2f * 10f) / 10f + "\u2665";
            lines[i] = s;
            w = Math.max(w, mc.textRenderer.getWidth(s));
        }
        Hud.panel(context, "betterNear", p[0], p[1], w + 12, 14 + rows * 11);
        Hud.text(context, "betterNear", title, p[0] + 6, p[1] + 5);
        for (int i = 0; i < rows; i++) Hud.text(context, "betterNear", lines[i], p[0] + 6, p[1] + 16 + i * 11);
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

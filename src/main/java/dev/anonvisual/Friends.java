package dev.anonvisual;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Friend: список ников друзей. Рядом с ником друга в игре рисуется буква F. Только на экране игрока, серверу ничего не уходит. */
public final class Friends {
    private static final Formatting[] COLORS = {Formatting.GREEN, Formatting.GOLD, Formatting.AQUA, Formatting.LIGHT_PURPLE};

    private Friends() {}

    /** Показывать ли выбранные в визуалах скины на этом игроке: на себе всегда, на друзьях — если режим «Мне и друзьям». */
    public static boolean shows(net.minecraft.entity.Entity player, int mode) {
        net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
        if (player == mc.player) return true;
        return mode == 1 && player != null && is(player.getName().getString());
    }

    public static boolean is(String name) {
        if (name == null) return false;
        for (String f : AnonVisual.config.friends) if (f.equalsIgnoreCase(name)) return true;
        return false;
    }

    public static boolean add(String name) {
        name = name.trim();
        if (name.isEmpty() || name.length() > 32 || is(name)) return false;
        AnonVisual.config.friends.add(name);
        AnonVisual.config.save();
        return true;
    }

    public static void remove(String name) {
        AnonVisual.config.friends.removeIf(f -> f.equalsIgnoreCase(name));
        AnonVisual.config.save();
    }

    /** Добавляет «F» к отображаемому имени друга. */
    public static void tag(AbstractClientPlayerEntity player, PlayerEntityRenderState state) {
        try {
            if (!Settings.on("friend.tag") || state.displayName == null) return;
            if (!is(player.getGameProfile().getName())) return;
            Formatting color = COLORS[Math.max(0, Math.min(COLORS.length - 1, Settings.getInt("friend.color")))];
            state.displayName = Text.empty()
                    .append(Text.literal("[F] ").formatted(color, Formatting.BOLD))
                    .append(state.displayName);
        } catch (Throwable ignored) {
        }
    }
}

package dev.anonvisual;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AutoTP Accept: когда друг из твоего списка просит телепортироваться, сам отправляет /tpaccept.
 * Просьба узнаётся по тексту сообщения сервера (tpa, teleport, телепорт) и имени друга в нём.
 */
public final class AutoTpAccept {
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");
    private static long last;

    private AutoTpAccept() {}

    public static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !Extras.on("autoTpAccept")) return;
            check(message.getString());
        });
    }

    private static void check(String text) {
        String low = text.toLowerCase(Locale.ROOT);
        boolean request = low.contains("tpa") || low.contains("teleport") || low.contains("телепорт");
        if (!request) return;
        // сообщения о принятии и отклонении не считаем просьбой
        if (low.contains("accepted") || low.contains("принят") || low.contains("denied") || low.contains("отклон")) return;
        Matcher m = NAME.matcher(text);
        while (m.find()) {
            if (!Friends.is(m.group())) continue;
            long now = System.currentTimeMillis();
            if (now - last < 1500) return;
            last = now;
            MinecraftClient mc = MinecraftClient.getInstance();
            mc.execute(() -> {
                if (mc.getNetworkHandler() != null) mc.getNetworkHandler().sendChatCommand("tpaccept");
            });
            return;
        }
    }
}

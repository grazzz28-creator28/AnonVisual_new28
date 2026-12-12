package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.text.Text;
import net.minecraft.world.World;

/**
 * Auto Command: сам вводит в чат команду, заданную в настройках функции.
 * Работает при входе в мир, по таймеру или обоими способами. Это то же самое, что набрать её руками.
 */
public final class AutoCommand {
    private static World lastWorld;
    private static boolean wasOn;
    private static long joinAt;
    private static boolean sentJoin;
    private static long nextTimer;

    private AutoCommand() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(AutoCommand::tick);
    }

    private static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.getNetworkHandler() == null) {
            lastWorld = null;
            wasOn = false;
            return;
        }
        boolean on = Extras.on("autoCommand");
        if (!on) {
            wasOn = false;
            return;
        }
        long now = System.currentTimeMillis();
        if (!wasOn || mc.world != lastWorld) {
            wasOn = true;
            lastWorld = mc.world;
            joinAt = now + Settings.getInt("autoCommand.delay") * 1000L;
            sentJoin = false;
            nextTimer = joinAt + Settings.getInt("autoCommand.interval") * 1000L;
        }
        int mode = Settings.getInt("autoCommand.mode");
        if (mc.currentScreen != null) return; // при открытом окне ждём
        if ((mode == 0 || mode == 2) && !sentJoin && now >= joinAt) {
            sentJoin = true;
            send(mc, false);
        }
        if ((mode == 1 || mode == 2) && now >= Math.max(nextTimer, joinAt)) {
            nextTimer = now + Settings.getInt("autoCommand.interval") * 1000L;
            send(mc, false);
        }
    }

    /** Вводит сохранённую команду: с «/» как команду, без него как обычное сообщение. */
    public static void send(MinecraftClient mc, boolean feedback) {
        String text = AnonVisual.config.autoCommand == null ? "" : AnonVisual.config.autoCommand.trim();
        ClientPlayNetworkHandler handler = mc.getNetworkHandler();
        if (text.isEmpty() || text.length() > 256 || handler == null || mc.player == null) {
            if (feedback && mc.inGameHud != null) {
                mc.inGameHud.setOverlayMessage(Text.literal("Auto Command: команда не задана"), false);
            }
            return;
        }
        if (text.startsWith("/")) handler.sendChatCommand(text.substring(1));
        else handler.sendChatMessage(text);
        if (feedback && mc.inGameHud != null) {
            mc.inGameHud.setOverlayMessage(Text.literal("Auto Command: отправлено"), false);
        }
    }
}

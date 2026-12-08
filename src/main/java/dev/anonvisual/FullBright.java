package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.text.Text;

/** FullBright: максимальная яркость в одиночном мире. */
public final class FullBright {
    private static boolean warned; // подсказка уже показана в этом мире
    private static Object warnedWorld;

    private FullBright() {}

    private static BrightRules.State state(MinecraftClient mc) {
        boolean local = mc.isIntegratedServerRunning() && mc.getServer() != null;
        int players = mc.getNetworkHandler() == null ? 0 : mc.getNetworkHandler().getPlayerList().size();
        return BrightRules.state(local, local && mc.getServer().isRemote(), players,
                mc.player.hasStatusEffect(StatusEffects.DARKNESS));
    }

    /** Нужно ли прямо сейчас делать картинку полностью светлой. */
    public static boolean active() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return AnonVisual.config != null && mc.player != null && mc.world != null
                && Extras.on("fullBright") && state(mc) == BrightRules.State.ON;
    }

    public static void register() {
        // один раз объясняет, почему включённая функция не действует
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || mc.world == null || !Extras.on("fullBright")) {
                warned = false;
                return;
            }
            if (warnedWorld != mc.world) {
                warnedWorld = mc.world;
                warned = false;
            }
            if (!warned && mc.currentScreen == null && state(mc) == BrightRules.State.MULTIPLAYER) {
                warned = true;
                mc.player.sendMessage(Text.literal("FullBright работает только в одиночном мире"), true);
            }
        });
    }
}

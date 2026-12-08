package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

/**
 * Sprint: пока ты идёшь вперёд, мод держит клавишу бега за тебя.
 * Все правила игры остаются: скорость обычная, при голоде бежать нельзя.
 */
public final class Sprint {
    private static boolean forced; // клавишу бега сейчас держит мод
    private static boolean warned;

    private Sprint() {}

    public static void register() {
        // начало такта: игра прочитает клавишу позже в этом же такте
        ClientTickEvents.START_CLIENT_TICK.register(Sprint::tick);
    }

    private static void tick(MinecraftClient mc) {
        boolean enabled = Extras.on("sprint");
        if (!enabled) warned = false;
        boolean toggleMode = enabled && mc.options.getSprintToggled().getValue();
        // при «переключении» в настройках игры нажатия от мода сбивали бы бег
        if (toggleMode && !warned && mc.player != null && mc.currentScreen == null) {
            warned = true;
            mc.player.sendMessage(Text.literal("Sprint: в управлении выбери для бега «Удерживать»"), true);
        }

        boolean want = enabled && !toggleMode && mc.player != null && mc.currentScreen == null
                && mc.options.forwardKey.isPressed();
        if (want) {
            mc.options.sprintKey.setPressed(true);
            forced = true;
        } else if (forced) {
            forced = false;
            // отпускаем только своё нажатие: если ты сам держишь клавишу бега, она остаётся нажатой
            mc.options.sprintKey.setPressed(!toggleMode && mc.currentScreen == null && Binds.down(mc,
                    KeyBindingHelper.getBoundKeyOf(mc.options.sprintKey).getTranslationKey()));
        }
    }
}

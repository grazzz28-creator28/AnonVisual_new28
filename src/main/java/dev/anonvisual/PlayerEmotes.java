package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * PlayerEmotes: по клавише B (меняется в управлении) открывается круговое меню эмоций.
 * Выбор: отпустить B на нужном слоте, либо щёлкнуть ЛКМ; ПКМ по слоту меняет эмоцию. Только вид, на игру не влияет.
 */
public final class PlayerEmotes {
    public static final int SLOTS = 8;
    private static KeyBinding key;
    private static Perspective before;

    private PlayerEmotes() {}

    public static void register() {
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.anonvisual.player_emotes", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "category.anonvisual"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.wasPressed()) {
                if (!Extras.on("playerEmotes") || mc.currentScreen != null || mc.player == null) continue;
                mc.setScreen(new EmoteWheelScreen(key));
            }
            // вернуть прежний вид камеры, когда эмоция закончилась
            if (before != null && Emotes.current() < 0) {
                if (mc.options.getPerspective() == Perspective.THIRD_PERSON_BACK) mc.options.setPerspective(before);
                before = null;
            }
        });
    }

    /** Номер эмоции в слоте или -1, если слот пустой. */
    public static int slotEmote(int slot) {
        int v = Settings.getInt("playerEmotes.s" + (slot + 1));
        return v >= 0 && v < Cosmetics.EMOTE_NAMES.length ? v : -1;
    }

    /** Следующая эмоция для слота (по кругу, последний пункт — «Пусто»). */
    public static void cycleSlot(int slot) {
        int cur = Settings.getInt("playerEmotes.s" + (slot + 1));
        int next = (cur + 1) % (Cosmetics.EMOTE_NAMES.length + 1);
        AnonVisual.config.values.put("playerEmotes.s" + (slot + 1), (float) next);
        AnonVisual.config.save();
    }

    public static void play(int emote) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Emotes.play(emote);
        if (Emotes.current() >= 0 && Settings.on("playerEmotes.thirdPerson") && mc.options.getPerspective().isFirstPerson()) {
            before = mc.options.getPerspective();
            mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        }
    }

    public static boolean isKey(int keyCode, int scanCode) {
        return key != null && key.matchesKey(keyCode, scanCode);
    }
}

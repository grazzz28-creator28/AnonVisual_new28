package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.Random;

/**
 * CreamyKey: мягкие «кремовые» звуки клавиатуры и мыши при каждом нажатии (звуки слышишь только ты).
 * Звуки сделаны вручную: глухой «тук» клавиши, отдельный звук пробела/Enter и тихий щелчок мыши.
 */
public final class CreamyKey {
    private static final Random RND = new Random();
    private static int last = -1;

    private CreamyKey() {}

    private static boolean allowed(MinecraftClient mc, String key) {
        if (mc == null || !Extras.on("creamyKey") || !Settings.on("creamyKey." + key)) return false;
        return Settings.on("creamyKey.menus") || mc.currentScreen == null;
    }

    private static float pitchBase() {
        return switch (Settings.getInt("creamyKey.style")) {
            case 1 -> 0.78f; // глубокий
            case 2 -> 1.28f; // звонкий
            default -> 1.0f;
        };
    }

    private static void play(String id, float pitch, float vol) {
        float v = vol * Settings.get("creamyKey.volume");
        if (v <= 0.01f) return;
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(
                SoundEvent.of(Identifier.of("anonvisual", id)), pitch, Math.min(1f, v)));
    }

    /** Вызывается на каждое событие клавиатуры (action: 1 нажатие, 0 отпускание, 2 повтор). */
    public static void onKey(int key, int action) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (action == GLFW.GLFW_REPEAT || !allowed(mc, "keys")) return;
        float pitch = pitchBase() * (0.95f + RND.nextFloat() * 0.1f);
        if (action == GLFW.GLFW_PRESS) {
            if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER
                    || key == GLFW.GLFW_KEY_BACKSPACE) {
                play("ck_space", pitch, 0.9f);
            } else {
                int v;
                do {
                    v = RND.nextInt(4) + 1;
                } while (v == last);
                last = v;
                play("ck_key" + v, pitch, 0.8f);
            }
        } else if (Settings.on("creamyKey.release")) {
            play("ck_key_up", pitch, 0.6f);
        }
    }

    /** Вызывается на каждое событие кнопок мыши. */
    public static void onMouse(int button, int action) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (action == GLFW.GLFW_REPEAT || !allowed(mc, "mouse")) return;
        float pitch = pitchBase() * (0.96f + RND.nextFloat() * 0.08f);
        if (action == GLFW.GLFW_PRESS) play("ck_mouse_down", pitch, 0.85f);
        else if (Settings.on("creamyKey.release")) play("ck_mouse_up", pitch, 0.7f);
    }
}

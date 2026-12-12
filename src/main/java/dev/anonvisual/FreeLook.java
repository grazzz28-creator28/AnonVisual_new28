package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * Free Look: пока нажата клавиша, мышь вертит только камеру, а тело и прицел остаются на месте,
 * как при осмотре в режиме F5. После отпускания камера возвращается к направлению взгляда.
 */
public final class FreeLook {
    private static KeyBinding key;
    private static boolean active;
    private static boolean lastDown;
    private static Perspective before;
    private static float yaw, pitch;

    private FreeLook() {}

    public static void register() {
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.anonvisual.freelook", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "category.anonvisual"));
        ClientTickEvents.END_CLIENT_TICK.register(FreeLook::tick);
    }

    /** Камера сейчас свободна. */
    public static boolean active() {
        return active;
    }

    public static float yaw() {
        return yaw;
    }

    public static float pitch() {
        return pitch;
    }

    /** Движение мыши вертит камеру. Значения те же, что у игрока: 0,15 градуса на единицу. */
    public static void rotate(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = Math.max(-90f, Math.min(90f, pitch + (float) dy * 0.15f));
    }

    private static boolean down(MinecraftClient mc) {
        if (key == null) return false;
        InputUtil.Key bound = KeyBindingHelper.getBoundKeyOf(key);
        if (bound.getCategory() == InputUtil.Type.KEYSYM && bound.getCode() >= 0) {
            return InputUtil.isKeyPressed(mc.getWindow().getHandle(), bound.getCode());
        }
        return key.isPressed();
    }

    private static void tick(MinecraftClient mc) {
        boolean ok = mc.player != null && mc.world != null && mc.currentScreen == null && Extras.on("freeLook");
        boolean down = ok && down(mc);
        boolean want;
        if (Settings.getInt("freeLook.mode") == 1) {
            // переключатель: каждое нажатие включает или выключает
            want = active;
            if (down && !lastDown) want = !active;
            if (!ok) want = false;
        } else {
            want = down;
        }
        lastDown = down;
        if (want && !active) start(mc);
        else if (!want && active) stop(mc);
    }

    private static void start(MinecraftClient mc) {
        active = true;
        yaw = mc.player.getYaw();
        pitch = mc.player.getPitch();
        before = mc.options.getPerspective();
        if (Settings.getInt("freeLook.view") == 0 && before != Perspective.THIRD_PERSON_BACK) {
            mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        }
    }

    private static void stop(MinecraftClient mc) {
        active = false;
        if (before != null && mc.options.getPerspective() != before) mc.options.setPerspective(before);
        before = null;
    }
}

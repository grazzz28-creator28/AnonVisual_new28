package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.lwjgl.glfw.GLFW;

/** Осмотр ножа из Cosmetics по клавише G: нож крутится в руке от первого лица. Только вид, на игру не влияет. */
public final class KnifeInspect {
    private static final float DURATION = 3.4f;
    private static long start = -1L;

    private KnifeInspect() {}

    public static void register() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.anonvisual.inspect_knife", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.anonvisual"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.wasPressed()) {
                if (mc.currentScreen != null || mc.player == null) continue;
                if (CustomSword.isSword(mc.player.getMainHandStack()) && Cosmetics.knifeIndex(mc.player) >= 0) {
                    start = System.nanoTime();
                }
            }
        });
    }

    private static float ease(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return x * x * (3f - 2f * x);
    }

    /** Добавляет вращение к матрице модели ножа (ось клинка — Y модели). */
    public static void pose(MatrixStack m) {
        if (start < 0) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || !CustomSword.isSword(mc.player.getMainHandStack())) {
            start = -1L;
            return;
        }
        float t = (System.nanoTime() - start) / 1e9f;
        if (t > DURATION) {
            start = -1L;
            return;
        }
        float p = t / DURATION;
        float env = (float) Math.sin(Math.PI * Math.min(1f, p * 1.0f));
        env = (float) Math.sqrt(Math.max(0f, env));
        // вращение вокруг клинка: два оборота с плавным стартом и остановкой
        float roll = 720f * ease(p);
        // наклон «показать лезвие» и покачивание
        float tilt = 55f * env + 12f * (float) Math.sin(p * Math.PI * 6f) * env;
        float yaw = 35f * (float) Math.sin(p * Math.PI * 2f) * env;
        // вращаем вокруг середины рукояти
        m.translate(0f, 4f / 16f, 0f);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tilt));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(yaw));
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(roll));
        m.translate(0f, -4f / 16f, 0f);
    }
}

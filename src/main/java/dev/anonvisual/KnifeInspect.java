package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.lwjgl.glfw.GLFW;

import java.util.Map;

/**
 * Анимации ножей от первого лица (только вид, на игру не влияют):
 * осмотр по клавише G и короткий выход ножа при взятии в руку.
 * Бабочки: рукояти перекидываются вокруг оси; кинжал: бросок с вращением; остальные: плавный осмотр.
 */
public final class KnifeInspect {
    private static final float DURATION = 3.6f, DRAW = 1.0f;
    public static final String[] ANIMS = {"Осмотр", "Кручение", "Подброс", "Жонглёж", "Обеими руками", "Обратный хват", "Бросок и поимка", "Веер"};
    private static final float[] LEN = {3.6f, 2.6f, 2.2f, 3.4f, 3.6f, 3.0f, 2.8f, 3.0f};
    private static int anim = 0, cur = 0;
    private static long start = -1L;
    private static boolean draw;
    private static boolean wasSword;
    private static int lastSlot = -1;

    private KnifeInspect() {}

    public static void register() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.anonvisual.inspect_knife", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.anonvisual"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean holding = mc.player != null && CustomSword.isSword(mc.player.getMainHandStack())
                    && Cosmetics.knifeIndex(mc.player) >= 0;
            int slot = mc.player == null ? -1 : mc.player.getInventory().selectedSlot;
            // нож только что взят в руку: короткий выход
            if (holding && (!wasSword || slot != lastSlot)) {
                start = System.nanoTime();
                draw = true;
            }
            wasSword = holding;
            lastSlot = slot;
            while (key.wasPressed()) {
                if (mc.currentScreen != null || mc.player == null) continue;
                if (holding) {
                    start = System.nanoTime();
                    draw = false;
                    mc.inGameHud.setOverlayMessage(net.minecraft.text.Text.literal("Анимация: " + ANIMS[anim]), false);
                    // следующее нажатие G запустит следующую анимацию
                    anim = (anim + 1) % ANIMS.length;
                    cur = (anim + ANIMS.length - 1) % ANIMS.length;
                }
            }
        });
    }

    private static float ease(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return x * x * (3f - 2f * x);
    }

    private static float time() {
        return start < 0 ? -1f : (System.nanoTime() - start) / 1e9f;
    }

    private static boolean active() {
        float t = time();
        if (t < 0) return false;
        if (t > (draw ? DRAW : LEN[cur])) {
            start = -1L;
            return false;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || !CustomSword.isSword(mc.player.getMainHandStack())) {
            start = -1L;
            return false;
        }
        return true;
    }

    /** Поворот рукоятей ножа-бабочки: перекидывание туда-обратно. Вне анимации рукояти раскрыты. */
    public static void parts(String id, Map<String, ModelPart> parts) {
        ModelPart a = parts.get("hA"), b = parts.get("hB");
        if (a == null || b == null) return;
        float[] r = rolls();
        a.roll = r[0];
        b.roll = r[1];
    }

    /** Углы поворота рукоятей бабочки (A, B). */
    public static float[] rolls() {
        float ra = 0f, rb = 0f;
        if (CustomSword.first() && !draw && (cur == 0 || cur == 1) && active()) {
            float t = time();
            // 0.6 с на каждое движение: A закрывается, B закрывается, затем оба раскрываются в обратную сторону
            float[] seg = {0.2f, 0.8f, 1.4f, 2.0f, 2.6f, 3.2f};
            float pi = (float) Math.PI;
            if (t < seg[0]) { /* раскрыт */ }
            else if (t < seg[1]) ra = pi * ease((t - seg[0]) / (seg[1] - seg[0]));
            else if (t < seg[2]) { ra = pi; rb = -pi * ease((t - seg[1]) / (seg[2] - seg[1])); }
            else if (t < seg[3]) { ra = pi + pi * ease((t - seg[2]) / (seg[3] - seg[2])); rb = -pi; }
            else if (t < seg[4]) { ra = 2 * pi; rb = -pi - pi * ease((t - seg[3]) / (seg[4] - seg[3])); }
            else { ra = 2 * pi; rb = -2 * pi; }
        }
        return new float[]{ra, rb};
    }

    /** Добавляет движение к матрице модели ножа (ось клинка — Y модели). */
    public static void pose(MatrixStack m, String id) {
        if (!active()) return;
        float t = time();
        float pi = (float) Math.PI;
        m.translate(0f, 4f / 16f, 0f);
        if (draw) {
            // выход ножа: быстрый оборот вокруг клинка и подъём из-за нижнего края
            float p = t / DRAW;
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(70f * (1f - ease(p))));
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(360f * ease(p)));
        } else if (cur == 1) {
            // кручение вокруг рукояти, как на пальце
            float p = t / LEN[1];
            float env = (float) Math.sin(pi * Math.min(1f, p));
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(30f * env));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(1440f * ease(p)));
        } else if (cur == 2 || cur == 3) {
            // подброс и поимка: кувырки в воздухе (подъём делает offset)
            float p = t / LEN[cur];
            float flips = cur == 2 ? 2f : 4f;
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(360f * flips * ease(p)));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(20f * (float) Math.sin(p * pi * 2f)));
        } else if (cur == 4) {
            // нож держат перед собой на двух руках: поднят, слегка покачивается, лезвие повёрнуто к зрителю
            float p = t / LEN[4];
            float env = ease(Math.min(1f, p * 4f)) * ease(Math.min(1f, (1f - p) * 4f));
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-35f * env));
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(35f * env + 25f * (float) Math.sin(p * pi * 2f) * env));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(8f * (float) Math.sin(p * pi * 5f) * env));
        } else if (cur == 6) {
            // высокий бросок: три кувырка и оборот вокруг оси клинка, поимка
            float p = t / LEN[6];
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(1080f * ease(p)));
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(360f * ease(p)));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-20f * (float) Math.sin(p * pi)));
        } else if (cur == 7) {
            // веер: нож крутится плоскостью клинка к зрителю, покачиваясь
            float p = t / LEN[7];
            float env = (float) Math.sin(pi * Math.min(1f, p));
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(900f * ease(p)));
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-30f * env + 12f * (float) Math.sin(p * pi * 6f) * env));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(25f * (float) Math.sin(p * pi * 3f) * env));
        } else if (cur == 5) {
            // переворот в обратный хват и обратно
            float p = t / LEN[5];
            float env = ease(Math.min(1f, p * 3f)) * ease(Math.min(1f, (1f - p) * 3f));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180f * env));
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(30f * (float) Math.sin(p * pi * 4f) * env));
        } else if (id.startsWith("knife_spiked")) {
            // бросок: кувырок вперёд и вращение вокруг клинка, затем поимка
            float p = t / DURATION;
            float env = (float) Math.sin(pi * Math.min(1f, p));
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(1080f * ease(p)));
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(720f * ease(p)));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(25f * env));
        } else if (id.contains("butterfly") || id.contains("balisong")) {
            // бабочка: рукояти крутятся сами, нож слегка поворачивается, чтобы было видно лезвие
            float p = t / DURATION;
            float env = (float) Math.sin(pi * Math.min(1f, p));
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(40f * (float) Math.sin(p * pi * 2f) * env));
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(25f * env));
        } else {
            float p = t / DURATION;
            float env = (float) Math.sqrt(Math.max(0f, Math.sin(pi * Math.min(1f, p))));
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(55f * env + 12f * (float) Math.sin(p * pi * 6f) * env));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(35f * (float) Math.sin(p * pi * 2f) * env));
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(720f * ease(p)));
        }
        m.translate(0f, -4f / 16f, 0f);
    }

    /** Сдвиг ножа в пространстве предмета в руке (до поворотов модели): подброс, подъём, выдвижение вперёд. */
    public static void offset(MatrixStack m) {
        if (!active()) return;
        float t = time();
        float pi = (float) Math.PI;
        if (draw) {
            // выход: нож поднимается снизу
            m.translate(0f, -0.9f * (1f - ease(t / DRAW)), 0f);
            return;
        }
        if (cur == 6) {
            float p = t / LEN[6];
            m.translate(0f, 1.5f * (float) Math.sin(pi * Math.min(1f, p)), 0f);
        } else if (cur == 2) {
            float p = t / LEN[2];
            m.translate(0f, 1.1f * (float) Math.sin(pi * Math.min(1f, p)), 0f);
        } else if (cur == 3) {
            float p = t / LEN[3];
            m.translate(0f, 0.95f * Math.abs((float) Math.sin(pi * 2f * Math.min(1f, p))), 0f);
        } else if (cur == 4) {
            float p = t / LEN[4];
            float env = ease(Math.min(1f, p * 4f)) * ease(Math.min(1f, (1f - p) * 4f));
            m.translate(-0.25f * env, 0.3f * env, 0f);
        }
    }
}

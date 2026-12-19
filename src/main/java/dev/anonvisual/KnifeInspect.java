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
    // тип ножа: 0 бабочка/балисонг, 1 карамбит, 2 штык-нож M9, 3 складной, 4 танто, 5 боуи, 6 прочие
    private static final String[][] NAMES = {
            {"Складывание клинка", "Вертушка рукоятей"},
            {"Кручение за кольцо", "Смена хвата"},
            {"Кручение в руке", "Кручение за кольцо"},
            {"Подброс и щелчок", "Веер"},
            {"Серия ударов", "Обратный хват"},
            {"Подброс", "Осмотр клинка"},
            {"Бросок и поимка", "Жонглёж"}};
    private static final float[][] LENS = {
            {3.6f, 3.4f}, {3.0f, 3.2f}, {3.0f, 3.0f}, {2.6f, 3.0f}, {2.6f, 3.0f}, {2.6f, 3.4f}, {2.8f, 3.4f}};
    private static int type = 6;
    private static final float[] ANIM_IDX = new float[7];
    private static int cur = 0;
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
            if (holding) type = typeOf(ModelList.swordId(Cosmetics.knifeIndex(mc.player)));
            int slot = mc.player == null ? -1 : mc.player.getInventory().selectedSlot;
            // нож только что взят в руку: короткий выход
            if (holding && (!wasSword || slot != lastSlot)) {
                start = System.nanoTime();
                draw = true;
                cur = 0;
            }
            wasSword = holding;
            lastSlot = slot;
            while (key.wasPressed()) {
                if (mc.currentScreen != null || mc.player == null) continue;
                if (holding) {
                    start = System.nanoTime();
                    draw = false;
                    int n = NAMES[type].length;
                    cur = ((int) ANIM_IDX[type]) % n;
                    ANIM_IDX[type] = (cur + 1) % n;
                    mc.inGameHud.setOverlayMessage(net.minecraft.text.Text.literal("Анимация: " + NAMES[type][cur]), false);
                }
            }
        });
    }

    private static int typeOf(String id) {
        if (id == null) return 6;
        if (id.contains("butterfly") || id.contains("balisong")) return 0;
        if (id.contains("karambit")) return 1;
        if (id.contains("bayonet")) return 2;
        if (id.contains("flip")) return 3;
        if (id.contains("tanto")) return 4;
        if (id.contains("bowie")) return 5;
        return 6;
    }

    private static float len() { return LENS[type][cur]; }

    /** Поворот вокруг точки (в пикселях модели). */
    private static void rot(MatrixStack m, float px, float py, RotationAxis ax, float deg) {
        m.translate(px / 16f, py / 16f, 0f);
        m.multiply(ax.rotationDegrees(deg));
        m.translate(-px / 16f, -py / 16f, 0f);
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
        if (t > (draw ? DRAW : len())) {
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

    /** Углы поворота рукоятей бабочки (A, B). Вне анимации рукояти раскрыты. */
    public static float[] rolls() {
        float ra = 0f, rb = 0f;
        if (CustomSword.first() && !draw && type == 0 && active()) {
            float t = time();
            float pi = (float) Math.PI;
            if (cur == 0) {
                // нож держат за одну рукоять: клинок уходит в рукояти, замирает и раскладывается в другую сторону, затем обратно
                float[] seg = {0.2f, 0.8f, 1.4f, 1.9f, 2.5f, 3.1f};
                if (t < seg[0]) { /* раскрыт */ }
                else if (t < seg[1]) ra = pi * ease((t - seg[0]) / (seg[1] - seg[0]));
                else if (t < seg[2]) { ra = pi; rb = -pi * ease((t - seg[1]) / (seg[2] - seg[1])); }
                else if (t < seg[3]) { ra = pi; rb = -pi; }
                else if (t < seg[4]) { ra = pi + pi * ease((t - seg[3]) / (seg[4] - seg[3])); rb = -pi; }
                else if (t < seg[5]) { ra = 2 * pi; rb = -pi - pi * ease((t - seg[4]) / (seg[5] - seg[4])); }
                else { ra = 2 * pi; rb = -2 * pi; }
            } else {
                // вертушка: обе рукояти быстро проворачиваются несколько раз с запаздыванием друг за другом
                float p = Math.min(1f, t / len());
                ra = 6f * pi * ease(p);
                rb = -6f * pi * ease(Math.max(0f, p - 0.08f) / 0.92f);
            }
        }
        return new float[]{ra, rb};
    }

    /** Добавляет движение к матрице модели ножа (ось клинка — Y модели, рукоять в сторону +Y). */
    public static void pose(MatrixStack m, String id) {
        if (!active()) return;
        float t = time();
        float pi = (float) Math.PI;
        if (draw) {
            float p = t / DRAW;
            rot(m, 0f, 4f, RotationAxis.POSITIVE_X, 70f * (1f - ease(p)));
            rot(m, 0f, 4f, RotationAxis.POSITIVE_Y, 360f * ease(p));
            return;
        }
        float p = Math.min(1f, t / len());
        float env = (float) Math.sin(pi * p);
        float soft = ease(Math.min(1f, p * 4f)) * ease(Math.min(1f, (1f - p) * 4f));
        switch (type) {
            case 0 -> {
                // бабочка: кисть покачивается, клинок разворачивается к зрителю
                rot(m, 0f, 6f, RotationAxis.POSITIVE_X, 25f * soft);
                rot(m, 0f, 6f, RotationAxis.POSITIVE_Y, (cur == 0 ? 40f : 70f) * (float) Math.sin(p * pi * 2f) * soft);
                if (cur == 1) rot(m, 0f, 6f, RotationAxis.POSITIVE_Z, 25f * (float) Math.sin(p * pi * 4f) * soft);
            }
            case 1 -> {
                if (cur == 0) {
                    // кольцо на пальце: клинок описывает круги, раскрутка и торможение
                    rot(m, 2.9f, 10.2f, RotationAxis.POSITIVE_X, 28f * soft);
                    rot(m, 2.9f, 10.2f, RotationAxis.POSITIVE_Z, 1620f * ease(p));
                } else {
                    // смена хвата: круг за кольцо, затем кувырок вокруг рукояти
                    float a = ease(Math.min(1f, p * 1.6f));
                    float b = ease(Math.max(0f, p - 0.45f) / 0.55f);
                    rot(m, 2.9f, 10.2f, RotationAxis.POSITIVE_Z, 720f * a);
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_X, 360f * b);
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_Y, 25f * env);
                }
            }
            case 2 -> {
                if (cur == 0) {
                    // нож вращается в ладони вокруг рукояти
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_X, -25f * soft);
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_Z, 1080f * ease(p));
                } else {
                    // нож за кольцо на пальце
                    rot(m, -3.4f, -0.3f, RotationAxis.POSITIVE_X, 25f * soft);
                    rot(m, -3.4f, -0.3f, RotationAxis.POSITIVE_Z, -1440f * ease(p));
                }
            }
            case 3 -> {
                if (cur == 0) {
                    // подброс с кувырками и резкий щелчок при поимке
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_X, 720f * ease(p));
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_Z, 18f * (float) Math.sin(p * pi * 2f));
                } else {
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_Y, 900f * ease(p));
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_X, -30f * env + 12f * (float) Math.sin(p * pi * 6f) * env);
                }
            }
            case 4 -> {
                if (cur == 0) {
                    // серия колющих и режущих ударов
                    float sw = (float) Math.sin(p * pi * 6f);
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_X, -50f * soft);
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_Z, 55f * sw * soft);
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_Y, 20f * (float) Math.cos(p * pi * 6f) * soft);
                } else {
                    // перехват в обратный хват, взмах и возврат
                    float a = ease(Math.min(1f, p * 3f)) * ease(Math.min(1f, (1f - p) * 3f));
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_Z, 180f * a);
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_X, -35f * a + 40f * (float) Math.sin(p * pi * 5f) * a);
                }
            }
            case 5 -> {
                if (cur == 0) {
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_X, 720f * ease(p));
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_Y, 360f * ease(p));
                } else {
                    // медленный осмотр: клинок поворачивается гранями к свету
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_X, -40f * soft);
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_Y, 720f * ease(p));
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_Z, 20f * (float) Math.sin(p * pi * 2f) * soft);
                }
            }
            default -> {
                if (cur == 0) {
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_X, 1080f * ease(p));
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_Y, 720f * ease(p));
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_Z, 25f * env);
                } else {
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_X, 1440f * ease(p));
                    rot(m, 0f, 5f, RotationAxis.POSITIVE_Z, 20f * (float) Math.sin(p * pi * 2f));
                }
            }
        }
    }

    /** Сдвиг ножа в пространстве предмета в руке (до поворотов модели): подброс, подъём, выдвижение вперёд. */
    public static void offset(MatrixStack m) {
        if (!active()) return;
        float t = time();
        float pi = (float) Math.PI;
        if (draw) {
            m.translate(0f, -0.9f * (1f - ease(t / DRAW)), 0f);
            return;
        }
        float p = Math.min(1f, t / len());
        float env = (float) Math.sin(pi * p);
        float soft = ease(Math.min(1f, p * 4f)) * ease(Math.min(1f, (1f - p) * 4f));
        switch (type) {
            case 3 -> { if (cur == 0) m.translate(0f, 1.1f * env, 0f); else m.translate(-0.15f * soft, 0.2f * soft, 0f); }
            case 5 -> { if (cur == 0) m.translate(0f, 1.2f * env, 0f); else m.translate(-0.2f * soft, 0.25f * soft, 0f); }
            case 6 -> { if (cur == 0) m.translate(0f, 1.5f * env, 0f); else m.translate(0f, 0.95f * Math.abs((float) Math.sin(pi * 2f * p)), 0f); }
            case 4 -> { if (cur == 0) m.translate(0f, 0.25f * soft, -0.3f * Math.abs((float) Math.sin(p * pi * 6f)) * soft); else m.translate(-0.1f * soft, 0.2f * soft, 0f); }
            case 1 -> m.translate(-0.1f * soft, 0.25f * soft, 0f);
            case 2 -> m.translate(-0.1f * soft, 0.25f * soft, 0f);
            case 0 -> m.translate(-0.1f * soft, 0.2f * soft, 0f);
            default -> {}
        }
    }
}

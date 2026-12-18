package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;

import java.lang.ref.WeakReference;

/** Эмоции: на несколько секунд двигают руки, голову и тело вашего персонажа (видно от третьего лица, F5). */
public final class Emotes {
    private static int current = -1;
    private static long start;
    private static WeakReference<PlayerEntityRenderState> self = new WeakReference<>(null);

    private Emotes() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(Emotes::tick);
    }

    public static int current() {
        return current;
    }

    public static void play(int index) {
        if (current == index) {
            current = -1;
            return;
        }
        current = index;
        start = System.currentTimeMillis();
    }

    public static void stop() {
        current = -1;
    }

    private static float time() {
        return (System.currentTimeMillis() - start) / 1000f;
    }

    private static void tick(MinecraftClient mc) {
        if (current < 0) return;
        if (mc.player == null || mc.world == null) {
            current = -1;
            return;
        }
        float t = time();
        if (t > Settings.get("emotes.duration")) current = -1;
        else if (t > 0.4f && Settings.on("emotes.stop")
                && (mc.player.getVelocity().horizontalLengthSquared() > 0.004 || !mc.player.isOnGround())) current = -1;
    }

    private static float offX, offZ;

    /** Запоминает состояние своего игрока и задаёт визуальное движение модели (позиция в мире не меняется). */
    public static void mark(PlayerEntityRenderState state) {
        offX = 0f;
        offZ = 0f;
        if (current < 0) return;
        self = new WeakReference<>(state);
        // если игрок реально идёт, не двигаем модель сами
        if (state.limbAmplitudeMultiplier > 0.15f) return;
        float t = time();
        float vx = 0f, vz = 0f;
        float yaw = state.bodyYaw * (float) Math.PI / 180f;
        if (current == 1 || current == 2) {
            // танец / «ура»: бег по кругу
            float r = current == 1 ? 0.7f : 1.1f, w = current == 1 ? 1.9f : 2.3f;
            offX = r * (float) Math.sin(w * t);
            offZ = r * (1f - (float) Math.cos(w * t));
            vx = r * w * (float) Math.cos(w * t);
            vz = r * w * (float) Math.sin(w * t);
            state.bodyYaw = (float) Math.toDegrees(Math.atan2(-vx, vz));
        } else if (current == 4) {
            // аплодисменты: шаги из стороны в сторону
            float a = 0.6f * (float) Math.sin(2.2f * t);
            offX = -(float) Math.cos(yaw) * a;
            offZ = -(float) Math.sin(yaw) * a;
        } else if (current == 0) {
            // приветствие: шаг вперёд-назад
            float a = 0.5f * (float) Math.sin(1.6f * t);
            offX = -(float) Math.sin(yaw) * a;
            offZ = (float) Math.cos(yaw) * a;
        } else if (current == 7) {
            // вращение вокруг себя
            state.bodyYaw += t * 330f;
            return;
        } else {
            return;
        }
        // ноги шагают, пока модель двигается
        state.limbAmplitudeMultiplier = 0.9f;
        state.limbFrequency = t * 4.5f;
    }

    /** Смещение модели в мировых осях для этого состояния (нулевое, если эмоция не играет). */
    public static float offsetX(Object state) {
        return current >= 0 && self.get() == state ? offX : 0f;
    }

    public static float offsetZ(Object state) {
        return current >= 0 && self.get() == state ? offZ : 0f;
    }

    /** Подпрыгивание всей модели: dy в пикселях вверх. */
    private static void bob(PlayerEntityModel m, float dy) {
        m.head.pivotY -= dy;
        m.body.pivotY -= dy;
        m.rightArm.pivotY -= dy;
        m.leftArm.pivotY -= dy;
        m.rightLeg.pivotY -= dy;
        m.leftLeg.pivotY -= dy;
    }

    /** Вызывается после расчёта поз модели игрока. */
    public static void apply(PlayerEntityModel m, PlayerEntityRenderState state) {
        if (current < 0 || self.get() != state) return;
        float t = time();
        boolean walking = state.limbAmplitudeMultiplier > 0.1f;
        switch (current) {
            case 0 -> { // помахать
                m.rightArm.pitch = -2.7f;
                m.rightArm.roll = -0.3f + (float) Math.sin(t * 9f) * 0.5f;
                m.head.yaw = -0.2f;
            }
            case 1 -> { // танец
                float s = (float) Math.sin(t * 6f);
                m.body.yaw = s * 0.4f;
                m.head.roll = s * 0.2f;
                m.rightArm.pitch = -2.5f + s * 0.6f;
                m.leftArm.pitch = -2.5f - s * 0.6f;
                m.rightArm.roll = 0.3f;
                m.leftArm.roll = -0.3f;
                bob(m, Math.abs((float) Math.sin(t * 6f)) * 1.5f);
                m.body.roll = s * 0.1f;
                if (!walking) {
                    m.rightLeg.pitch = s * 0.8f;
                    m.leftLeg.pitch = -s * 0.8f;
                    m.rightLeg.roll = 0.1f + Math.max(0f, s) * 0.2f;
                    m.leftLeg.roll = -0.1f - Math.max(0f, -s) * 0.2f;
                }
            }
            case 2 -> { // ура
                float s = (float) Math.sin(t * 10f) * 0.15f;
                m.rightArm.pitch = -3.0f;
                m.leftArm.pitch = -3.0f;
                m.rightArm.roll = 0.2f + s;
                m.leftArm.roll = -0.2f - s;
                m.head.pitch = -0.3f;
                bob(m, Math.abs((float) Math.sin(t * 5f)) * 2f);
                if (!walking) {
                    m.rightLeg.pitch = -0.2f;
                    m.leftLeg.pitch = 0.2f;
                }
            }
            case 3 -> { // поклон
                float p = 0.7f * Math.abs((float) Math.sin(Math.PI * t / 2.5));
                float k = p / 0.5f;
                m.body.pitch = p;
                m.body.pivotY += 3.2f * k;
                m.head.pivotY += 4.2f * k;
                m.head.pitch = p * 0.6f;
                m.rightArm.pivotY += 3.2f * k;
                m.leftArm.pivotY += 3.2f * k;
                m.rightArm.pitch += p * 0.8f;
                m.leftArm.pitch += p * 0.8f;
                m.rightLeg.pivotZ += 4f * k;
                m.leftLeg.pivotZ += 4f * k;
            }
            case 4 -> { // аплодисменты
                float s = 0.35f + 0.25f * (float) Math.sin(t * 14f);
                m.rightArm.pitch = -1.4f;
                m.leftArm.pitch = -1.4f;
                m.rightArm.yaw = -s;
                m.leftArm.yaw = s;
                m.body.yaw = (float) Math.sin(t * 7f) * 0.08f;
                bob(m, Math.abs((float) Math.sin(t * 7f)) * 0.5f);
            }
            case 6 -> { // «качок»: руки в стороны и вверх, мышцы напрягаются
                float s = (float) Math.sin(t * 7f) * 0.12f;
                m.rightArm.pitch = -0.9f + s;
                m.leftArm.pitch = -0.9f + s;
                m.rightArm.roll = -1.1f - s;
                m.leftArm.roll = 1.1f + s;
                m.head.pitch = -0.1f;
                bob(m, Math.abs((float) Math.sin(t * 3.5f)) * 0.6f);
            }
            case 7 -> { // вращение: руки чуть разведены
                m.rightArm.roll = -0.6f;
                m.leftArm.roll = 0.6f;
                m.head.pitch = -0.1f;
            }
            case 8 -> { // пожать плечами
                float k = Math.min(1f, t * 4f) * (0.7f + 0.3f * (float) Math.sin(t * 6f));
                m.rightArm.pitch = -0.7f * k;
                m.leftArm.pitch = -0.7f * k;
                m.rightArm.roll = -0.75f * k;
                m.leftArm.roll = 0.75f * k;
                m.rightArm.pivotY -= 1f * k;
                m.leftArm.pivotY -= 1f * k;
                m.head.roll = 0.18f * k;
                m.head.pitch = -0.05f * k;
            }
            case 9 -> { // рука-лицо
                float k = Math.min(1f, t * 3f);
                m.rightArm.pitch = -2.0f * k;
                m.rightArm.yaw = -0.7f * k;
                m.head.pitch = 0.35f * k;
                m.body.pitch = 0.08f * k;
            }
            default -> { // честь
                m.rightArm.pitch = -2.4f;
                m.rightArm.yaw = -0.5f;
                m.rightArm.roll = -0.2f;
                m.head.pitch = -0.05f;
            }
        }
        m.hat.copyTransform(m.head);
        m.jacket.copyTransform(m.body);
        m.rightSleeve.copyTransform(m.rightArm);
        m.leftSleeve.copyTransform(m.leftArm);
        m.rightPants.copyTransform(m.rightLeg);
        m.leftPants.copyTransform(m.leftLeg);
    }
}

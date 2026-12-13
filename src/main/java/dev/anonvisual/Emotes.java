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

    /** Запоминает состояние своего игрока, чтобы только оно получало позу. */
    public static void mark(PlayerEntityRenderState state) {
        if (current < 0) return;
        self = new WeakReference<>(state);
        // танец: тело покачивается и поворачивается, а не стоит как столб
        if (current == 1) state.bodyYaw += 28f * (float) Math.sin(time() * 3f);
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

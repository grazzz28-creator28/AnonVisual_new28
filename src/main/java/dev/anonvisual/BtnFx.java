package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

import java.util.HashMap;
import java.util.Map;

/**
 * Анимация кнопок меню: при наведении кнопка растёт, остальные кнопки группы чуть уменьшаются,
 * а при движении курсора по кнопке она наклоняется, как весы с грузиком. Тихий звук при наведении.
 * Только вид: на игру не влияет.
 */
public final class BtnFx {
    /** Состояние одной кнопки: наведение, поворот, скорость поворота, «приглушение», было ли наведение. */
    private static final class St {
        float hov, tilt, vel, dim;
        boolean was;
    }

    private static final Map<String, St> STATE = new HashMap<>();
    private static final Map<String, Boolean> HOT = new HashMap<>();
    private static final Map<String, Boolean> HOT_PREV = new HashMap<>();
    private static float dt = 0.016f;
    private static long lastSound;
    private static final java.util.Random RND = new java.util.Random();

    private BtnFx() {}

    /** Вызывать один раз за кадр меню. */
    public static void frame(float delta) {
        dt = Math.max(0.001f, Math.min(0.05f, delta));
        HOT_PREV.clear();
        HOT_PREV.putAll(HOT);
        HOT.clear();
    }

    /**
     * Начинает рисование кнопки с поворотом и масштабом. Обязательно парный вызов {@link #end}.
     * (dx, dy, w, h) — где кнопка рисуется, (hx, hy) — где она для мыши. grow — на сколько растёт (0.05 = 5%).
     */
    public static void begin(DrawContext c, String id, String group, float dx, float dy, float w, float h,
                             float hx, float hy, boolean over, double mx, double my, float grow) {
        c.getMatrices().push();
        if (!Settings.on("customMenu.btnAnim")) return;
        St s = STATE.get(id);
        if (s == null) {
            s = new St();
            s.was = over;
            STATE.put(id, s);
        }
        if (over && !s.was) hoverSound();
        s.was = over;
        if (over) HOT.put(group, true);
        float k = 1f - (float) Math.exp(-16f * dt);
        s.hov += ((over ? 1f : 0f) - s.hov) * k;
        boolean others = !over && HOT_PREV.getOrDefault(group, false);
        s.dim += ((others ? 1f : 0f) - s.dim) * k;
        // наклон: курсор правее центра — правая сторона опускается (как груз на чашке весов)
        float strength = Settings.get("customMenu.btnTilt");
        float maxDeg = (float) Math.toDegrees(Math.atan(3.6 / Math.max(10f, w / 2f)));
        maxDeg = Math.max(1.6f, Math.min(7f, maxDeg)) * strength;
        float rel = (float) Math.max(-1.0, Math.min(1.0, (mx - (hx + w / 2f)) / (w / 2f)));
        float target = over ? rel * maxDeg : 0f;
        // пружина с лёгким раскачиванием
        float accel = (target - s.tilt) * 260f - s.vel * 19f;
        s.vel += accel * dt;
        s.tilt += s.vel * dt;
        float scale = 1f + grow * s.hov - grow * 0.45f * s.dim;
        float cx = dx + w / 2f, cy = dy + h / 2f;
        c.getMatrices().translate(cx, cy, 0);
        c.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(s.tilt));
        c.getMatrices().scale(scale, scale, 1f);
        c.getMatrices().translate(-cx, -cy, 0);
    }

    public static void end(DrawContext c) {
        c.getMatrices().pop();
    }

    private static void hoverSound() {
        if (!Settings.on("customMenu.btnSound")) return;
        float vol = Settings.get("customMenu.btnVol");
        if (vol <= 0.01f) return;
        long now = System.nanoTime();
        if (now - lastSound < 40_000_000L) return;
        lastSound = now;
        float pitch = 0.94f + RND.nextFloat() * 0.14f;
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(
                SoundEvent.of(Identifier.of("anonvisual", "ui_hover")), pitch, vol));
    }
}

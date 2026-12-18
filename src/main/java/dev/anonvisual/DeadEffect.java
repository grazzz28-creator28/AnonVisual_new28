package dev.anonvisual;

import net.minecraft.client.MinecraftClient;

/** DeadEffect: после смерти камера плавно поднимается вверх, затем быстро улетает в небо. */
public final class DeadEffect {
    private static long start;

    private DeadEffect() {}

    /** Сколько блоков прибавить к высоте камеры сейчас; 0 — эффект не нужен. */
    public static double lift() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Extras.on("deadEffect") || mc.player == null || mc.getCameraEntity() != mc.player
                || !(mc.player.isDead() || mc.player.getHealth() <= 0f)) {
            start = 0;
            return 0;
        }
        long now = System.nanoTime();
        if (start == 0) start = now;
        double t = (now - start) / 1.0e9;
        double rise = Math.max(0.3, Settings.get("deadEffect.rise"));
        double h = Settings.get("deadEffect.height");
        double u = Math.min(t / rise, 1.0);
        double y = h * (u * u * (3 - 2 * u));
        if (t > rise) {
            double d = t - rise;
            y += Settings.get("deadEffect.speed") * d * d;
        }
        return y;
    }

    /** Прогресс 0..1 плавного разворота камеры вниз, на тело. */
    public static float lookDown() {
        if (!Settings.on("deadEffect.look") || start == 0) return 0f;
        double t = (System.nanoTime() - start) / 1.0e9;
        return (float) Math.min(1.0, t / Math.max(0.3, Settings.get("deadEffect.rise")));
    }
}

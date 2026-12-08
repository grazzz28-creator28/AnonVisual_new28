package dev.anonvisual;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Шкала перезарядки атаки у прицела и дистанция твоего последнего удара. */
public final class CombatHud {
    private static double distance = -1;
    private static long readyTime; // когда шкала заполнилась
    private static boolean wasReady = true;

    private CombatHud() {}

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && player == MinecraftClient.getInstance().player) {
                // расстояние от глаз до ближайшей точки тела
                Vec3d eye = player.getEyePos();
                Box box = entity.getBoundingBox();
                distance = eye.distanceTo(new Vec3d(MathHelper.clamp(eye.x, box.minX, box.maxX),
                        MathHelper.clamp(eye.y, box.minY, box.maxY),
                        MathHelper.clamp(eye.z, box.minZ, box.maxZ)));
            }
            return net.minecraft.util.ActionResult.PASS;
        });
    }

    static void reach(DrawContext context) {
        Hud.label(context, "reach", distance < 0 ? "Дистанция: —"
                : "Дистанция: " + String.format("%.2f", distance) + " бл.", Settings.on("reach.dot"));
    }

    /** Кольцо вокруг прицела заполняется, пока атака набирает полную силу. */
    static void ring(DrawContext context, MinecraftClient mc, int width, int height) {
        if (!Extras.on("attackRing") || !mc.options.getPerspective().isFirstPerson()) return;
        float charge = mc.player.getAttackCooldownProgress(0f);
        long now = System.currentTimeMillis();
        boolean ready = charge >= 1f;
        if (ready && !wasReady) readyTime = now;
        wasReady = ready;
        // после заполнения кольцо ненадолго вспыхивает и исчезает
        float fade = ready ? 1 - (now - readyTime) / 250f : 1f;
        if (fade <= 0.03f) return;
        int color = ready ? 0xFFFFFF : Settings.color("attackRing");
        int radius = Settings.getInt("attackRing.radius");
        int size = Settings.getInt("attackRing.thickness");
        int points = radius * 7;
        for (int i = 0; i < points; i++) {
            float part = (float) i / points;
            double a = part * Math.PI * 2 - Math.PI / 2;
            int x = (int) Math.floor(width / 2.0 + Math.cos(a) * radius - size / 2.0 + 0.5);
            int y = (int) Math.floor(height / 2.0 + Math.sin(a) * radius - size / 2.0 + 0.5);
            boolean filled = part <= charge;
            int alpha = Math.round((filled ? 230 : 55) * fade);
            context.fill(x, y, x + size, y + size, alpha << 24 | (filled ? color : 0x000000));
        }
    }
}

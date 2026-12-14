package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * HitRange: под игроками рисуется круг радиусом удара. Если ты внутри чужого круга, он краснеет.
 * Только рисунок на земле; рисуется у тех, кого видно.
 */
public final class HitRange {
    private HitRange() {}

    static void render(Draw d, MinecraftClient mc, long now, float delta) {
        if (!Extras.on("hitRange") || mc.world == null || mc.player == null) return;
        double radius = Settings.get("hitRange.radius");
        double range = Settings.get("hitRange.range");
        int rgb = Settings.color("hitRange");
        boolean self = Settings.on("hitRange.self");
        double t = now / 1000.0;
        for (PlayerEntity p : mc.world.getPlayers()) {
            boolean me = p == mc.player;
            if (me && !self) continue;
            if (!p.isAlive() || p.isSpectator() || p.isInvisible()) continue;
            double dist = mc.player.distanceTo(p);
            if (!me && (dist > range || !mc.player.canSee(p))) continue;
            Vec3d at = p.getLerpedPos(delta);
            boolean inside = !me && dist <= radius;
            int col = inside ? 0xFF4A4A : rgb;
            double fade = me ? 1 : Math.min(1, (range - dist) / 6.0);
            double pulse = inside ? 0.75 + 0.25 * Math.sin(t * 6) : 1;
            d.ground(0, at.x, at.y + 0.03, at.z, radius, 0, 0.05, col, 0.9 * fade * pulse, 0.12 * fade * pulse);
            d.ground(0, at.x, at.y + 0.03, at.z, radius * 0.985, 0, 0.14, col, 0.22 * fade * pulse, 0);
        }
    }
}

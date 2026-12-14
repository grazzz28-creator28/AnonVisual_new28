package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * CustomHitBox: рамки хитбоксов игроков и животных своим цветом и толщиной.
 * Рисуются только у тех, кого ты видишь (не сквозь стены).
 */
public final class CustomHitBox {
    private CustomHitBox() {}

    static void render(Draw d, MinecraftClient mc, float delta) {
        if (!Extras.on("customHitBox") || mc.world == null || mc.player == null) return;
        double range = Settings.get("customHitBox.range");
        double width = Settings.get("customHitBox.width") * 0.01;
        int rgb = Settings.color("customHitBox");
        boolean eye = Settings.on("customHitBox.eye");
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity le) || le == mc.player || le instanceof ArmorStandEntity) continue;
            boolean player = le instanceof PlayerEntity;
            boolean hostile = le instanceof HostileEntity;
            if (!Settings.on(player ? "customHitBox.players" : hostile ? "customHitBox.hostile" : "customHitBox.animals")) continue;
            if (!le.isAlive() || le.isInvisible() || le.isSpectator()) continue;
            double dist = mc.player.distanceTo(le);
            if (dist > range || !mc.player.canSee(le)) continue;
            Vec3d at = le.getLerpedPos(delta);
            Vec3d off = at.subtract(le.getPos());
            Box b = le.getBoundingBox().offset(off);
            double fade = Math.min(1, (range - dist) / 6.0);
            box(d, b, width, rgb, 0.95 * fade);
            if (eye) {
                double y = at.y + (le.getEyeY() - le.getY());
                line(d, b.minX, y, b.minZ, b.maxX, y, b.minZ, width, 0xFF4040, fade);
                line(d, b.maxX, y, b.minZ, b.maxX, y, b.maxZ, width, 0xFF4040, fade);
                line(d, b.maxX, y, b.maxZ, b.minX, y, b.maxZ, width, 0xFF4040, fade);
                line(d, b.minX, y, b.maxZ, b.minX, y, b.minZ, width, 0xFF4040, fade);
            }
        }
    }

    private static void line(Draw d, double x0, double y0, double z0, double x1, double y1, double z1,
                             double width, int rgb, double alpha) {
        List<double[]> pts = new ArrayList<>(2);
        pts.add(new double[]{x0, y0, z0});
        pts.add(new double[]{x1, y1, z1});
        d.line(pts, width, alpha, rgb, false);
    }

    private static void box(Draw d, Box b, double w, int rgb, double a) {
        double[] xs = {b.minX, b.maxX}, ys = {b.minY, b.maxY}, zs = {b.minZ, b.maxZ};
        for (int y = 0; y < 2; y++) {
            for (int i = 0; i < 2; i++) {
                line(d, xs[0], ys[y], zs[i], xs[1], ys[y], zs[i], w, rgb, a);
                line(d, xs[i], ys[y], zs[0], xs[i], ys[y], zs[1], w, rgb, a);
            }
        }
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) line(d, xs[x], ys[0], zs[z], xs[x], ys[1], zs[z], w, rgb, a);
        }
    }
}

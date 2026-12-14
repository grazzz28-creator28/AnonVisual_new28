package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * ShaderESP: игроки и мобы заливаются градиентом или обводятся каркасом по частям тела, над головой нимб.
 * Виды: 0 «Огонь», 1 «Каркас», 2 «Стекло». Только рисунок, на игру не влияет.
 */
public final class ShaderEsp {
    private ShaderEsp() {}

    static void render(Draw d, MinecraftClient mc, long now, float delta) {
        if (!Extras.on("shaderEsp") || mc.world == null || mc.player == null) return;
        int view = Settings.getInt("shaderEsp.view");
        double range = Settings.get("shaderEsp.range");
        boolean halo = Settings.on("shaderEsp.halo");
        int base = Settings.color("shaderEsp");
        double t = now / 1000.0;
        for (net.minecraft.entity.Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity le) || le == mc.player || le instanceof ArmorStandEntity) continue;
            boolean player = le instanceof PlayerEntity;
            if (!Settings.on(player ? "shaderEsp.players" : "shaderEsp.mobs")) continue;
            if (!le.isAlive() || le.isInvisible() || le.isSpectator()) continue;
            double dist = mc.player.distanceTo(le);
            if (dist > range) continue;
            if (!mc.player.canSee(le)) continue;
            double fade = Math.min(1, (range - dist) / 6.0);
            Vec3d at = le.getLerpedPos(delta);
            double yaw = Math.toRadians(MathHelper.lerpAngleDegrees(delta, le.prevBodyYaw, le.bodyYaw));
            double head = Math.toRadians(MathHelper.lerpAngleDegrees(delta, le.prevHeadYaw, le.headYaw));
            double h = le.getHeight();
            if (player) {
                // размеры частей тела игрока в блоках: ноги, туловище, руки, голова
                double s = h / 1.8;
                part(d, at, yaw, -0.25 * s, 0.25 * s, 0, 0.75 * s, -0.125 * s, 0.125 * s, view, base, t, fade, h);
                part(d, at, yaw, -0.25 * s, 0.25 * s, 0.75 * s, 1.5 * s, -0.125 * s, 0.125 * s, view, base, t, fade, h);
                part(d, at, yaw, -0.5 * s, -0.25 * s, 0.75 * s, 1.5 * s, -0.125 * s, 0.125 * s, view, base, t, fade, h);
                part(d, at, yaw, 0.25 * s, 0.5 * s, 0.75 * s, 1.5 * s, -0.125 * s, 0.125 * s, view, base, t, fade, h);
                part(d, at, head, -0.25 * s, 0.25 * s, 1.5 * s, 2.0 * s * 0.9375, -0.25 * s, 0.25 * s, view, base, t, fade, h);
            } else {
                double r = le.getWidth() / 2;
                part(d, at, yaw, -r, r, 0, h, -r, r, view, base, t, fade, h);
            }
            if (halo) halo(d, at.x, at.y + h + 0.28, at.z, 0.3 + le.getWidth() * 0.1, t, base, fade);
        }
    }

    /** Цвет в высоте ratio (0 ноги, 1 макушка) для вида. */
    private static int colorAt(int view, int base, double ratio, double t) {
        if (view == 0) {
            // огонь: снизу жёлтый, сверху цвет, по телу ползёт тёплая волна
            double k = Math.max(0, Math.min(1, ratio + 0.15 * Math.sin(t * 2.5 + ratio * 6)));
            return Draw.mix(0xFFC21A, base, k);
        }
        if (view == 2) return Draw.mix(Draw.whiten(base, 0.55), base, ratio);
        return Draw.whiten(base, 0.8);
    }

    private static double[] w(Vec3d at, double yaw, double lx, double y, double lz) {
        double c = Math.cos(yaw), s = Math.sin(yaw);
        return new double[]{at.x + lx * c - lz * s, at.y + y, at.z + lx * s + lz * c};
    }

    private static void part(Draw d, Vec3d at, double yaw, double x0, double x1, double y0, double y1,
                             double z0, double z1, int view, int base, double t, double fade, double h) {
        double g = 0.02;
        x0 -= g; x1 += g; y0 -= g; y1 += g; z0 -= g; z1 += g;
        double[][] c = new double[8][];
        for (int i = 0; i < 8; i++) {
            c[i] = w(at, yaw, (i & 1) == 0 ? x0 : x1, (i & 2) == 0 ? y0 : y1, (i & 4) == 0 ? z0 : z1);
        }
        if (view != 1) {
            double a = (view == 0 ? 0.55 : 0.32) * fade;
            int[] col = new int[8];
            for (int i = 0; i < 8; i++) {
                double yy = (i & 2) == 0 ? y0 : y1;
                col[i] = Draw.argb(colorAt(view, base, yy / h, t), a);
            }
            // шесть граней: индексы углов по циклу
            int[][] faces = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
            for (int[] f : faces) {
                d.quad(c[f[0]], col[f[0]], c[f[1]], col[f[1]], c[f[2]], col[f[2]], c[f[3]], col[f[3]]);
            }
        }
        if (view != 0) {
            int rgb = colorAt(view, base, 0.5, t);
            double a = (view == 1 ? 0.95 : 0.7) * fade;
            int[][] edges = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
            for (int[] e : edges) {
                List<double[]> pts = new ArrayList<>(2);
                pts.add(c[e[0]]);
                pts.add(c[e[1]]);
                d.line(pts, 0.025, a, rgb, false);
            }
        }
    }

    static void halo(Draw d, double x, double y, double z, double r, double t, int base, double fade) {
        List<double[]> ring = new ArrayList<>();
        for (int i = 0; i < 32; i++) {
            double a = Math.PI * 2 * i / 32;
            ring.add(new double[]{x + Math.cos(a) * r, y, z + Math.sin(a) * r});
        }
        d.line(ring, 0.035, 0.95 * fade, Draw.mix(base, 0xFF4A4A, 0.5), true);
        for (int i = 0; i < 3; i++) {
            double a = t * 1.5 + i * 2.09;
            d.orb(x + Math.cos(a) * r, y, z + Math.sin(a) * r, 0.07, Draw.whiten(base, 0.6), fade);
        }
    }
}

package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;
import org.joml.Matrix4f;

/** Рисует узор своего неба: картинку на сфере вокруг камеры и звёзды-точки. Вызывается из SkyRenderingMixin. */
public final class SkyDome {
    private static final Identifier DOME_ID = Identifier.of("anonvisual", "sky_pattern");
    private static final Identifier DOT_ID = Identifier.of("anonvisual", "sky_dot");
    private static final int W = 512;
    private static final int H = 256;
    private static final int LON = 48;
    private static final int LAT = 24;
    private static final float RADIUS = 90f;

    private static NativeImageBackedTexture dome;
    private static NativeImageBackedTexture dot;
    private static int domePattern = -1;
    private static float[] stars;
    private static int starsPattern = -1;

    private SkyDome() {}

    public static void render(MatrixStack matrices, VertexConsumerProvider.Immediate vertexConsumers) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!AnonVisual.config.sky || mc.world == null || mc.world.getRegistryKey() != World.OVERWORLD) return;
        int pattern = Settings.getInt("sky.pattern");
        if (pattern <= 0) return;
        try {
            ensure(mc, pattern);
        } catch (RuntimeException e) {
            return; // узор не должен ломать отрисовку мира
        }
        float strength = Settings.get("sky.strength");
        // в дождь и грозу узор приглушается, как и само небо
        strength *= 1f - 0.65f * mc.world.getRainGradient(1f);
        int alpha = Math.round(255 * Math.max(0f, Math.min(1f, strength)));
        if (alpha <= 2) return;

        double seconds = System.currentTimeMillis() / 1000.0;
        float drift = (float) (seconds * Settings.get("sky.drift") * 4.0 % 360.0);
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(drift));
        Matrix4f matrix = matrices.peek().getPositionMatrix();

        if (SkyPattern.hasDome(pattern)) {
            RenderLayer layer = RenderLayer.getCelestial(DOME_ID);
            drawDome(vertexConsumers.getBuffer(layer), matrix, alpha);
            vertexConsumers.draw(layer);
        }
        if (SkyPattern.hasStars(pattern) && stars != null) {
            RenderLayer layer = RenderLayer.getCelestial(DOT_ID);
            drawStars(vertexConsumers.getBuffer(layer), matrix, alpha, seconds);
            vertexConsumers.draw(layer);
        }
        matrices.pop();
    }

    private static void ensure(MinecraftClient mc, int pattern) {
        if (dot == null) {
            NativeImage image = new NativeImage(32, 32, true);
            put(image, SkyPattern.dot(32), 32, 32);
            dot = new NativeImageBackedTexture(image);
            dot.setFilter(true, false);
            mc.getTextureManager().registerTexture(DOT_ID, dot);
        }
        if (dome == null) {
            dome = new NativeImageBackedTexture(new NativeImage(W, H, true));
            dome.setFilter(true, false);
            mc.getTextureManager().registerTexture(DOME_ID, dome);
        }
        if (pattern != domePattern) {
            domePattern = pattern;
            NativeImage image = dome.getImage();
            if (image != null) {
                put(image, SkyPattern.hasDome(pattern) ? SkyPattern.generate(pattern, W, H) : new int[W * H], W, H);
                dome.upload();
            }
        }
        if (pattern != starsPattern) {
            starsPattern = pattern;
            stars = SkyPattern.hasStars(pattern) ? SkyPattern.stars(pattern, 12345L) : null;
        }
    }

    private static void put(NativeImage image, int[] pixels, int w, int h) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) image.setColorArgb(x, y, pixels[y * w + x]);
        }
    }

    private static void drawDome(VertexConsumer vc, Matrix4f m, int alpha) {
        for (int j = 0; j < LAT; j++) {
            double lat0 = (0.5 - j / (double) LAT) * Math.PI;
            double lat1 = (0.5 - (j + 1) / (double) LAT) * Math.PI;
            float v0 = j / (float) LAT;
            float v1 = (j + 1) / (float) LAT;
            for (int i = 0; i < LON; i++) {
                double lon0 = i / (double) LON * Math.PI * 2;
                double lon1 = (i + 1) / (double) LON * Math.PI * 2;
                float u0 = i / (float) LON;
                float u1 = (i + 1) / (float) LON;
                float[] a = point(lat0, lon0);
                float[] b = point(lat0, lon1);
                float[] c = point(lat1, lon1);
                float[] d = point(lat1, lon0);
                // квадрат рисуется с обеих сторон, чтобы не зависеть от отсечения граней
                quad(vc, m, a, u0, v0, b, u1, v0, c, u1, v1, d, u0, v1, alpha);
                quad(vc, m, d, u0, v1, c, u1, v1, b, u1, v0, a, u0, v0, alpha);
            }
        }
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float[] p1, float u1, float v1, float[] p2, float u2,
                             float v2, float[] p3, float u3, float v3, float[] p4, float u4, float v4, int alpha) {
        vc.vertex(m, p1[0], p1[1], p1[2]).texture(u1, v1).color(255, 255, 255, alpha);
        vc.vertex(m, p2[0], p2[1], p2[2]).texture(u2, v2).color(255, 255, 255, alpha);
        vc.vertex(m, p3[0], p3[1], p3[2]).texture(u3, v3).color(255, 255, 255, alpha);
        vc.vertex(m, p4[0], p4[1], p4[2]).texture(u4, v4).color(255, 255, 255, alpha);
    }

    private static float[] point(double lat, double lon) {
        double r = Math.cos(lat);
        return new float[]{(float) (RADIUS * r * Math.cos(lon)), (float) (RADIUS * Math.sin(lat)),
                (float) (RADIUS * r * Math.sin(lon))};
    }

    private static void drawStars(VertexConsumer vc, Matrix4f m, int alpha, double seconds) {
        for (int i = 0; i < stars.length / 6; i++) {
            float x = stars[i * 6];
            float y = stars[i * 6 + 1];
            float z = stars[i * 6 + 2];
            float size = stars[i * 6 + 3] * RADIUS;
            float bright = stars[i * 6 + 4];
            float tint = stars[i * 6 + 5];
            // мерцание: у каждой звезды своя фаза
            bright *= 0.78f + 0.22f * (float) Math.sin(seconds * (1.2 + tint * 2.0) + i * 1.7);
            int a = Math.round(alpha * Math.min(1f, bright));
            int red = Math.round(255 - 70 * tint);
            int green = Math.round(255 - 25 * tint);
            // два вектора, лежащие в плоскости, перпендикулярной направлению на звезду
            float ux = -z;
            float uz = x;
            float len = (float) Math.sqrt(ux * ux + uz * uz);
            if (len < 1e-4f) continue;
            ux /= len;
            uz /= len;
            float vx = y * uz;
            float vy = z * ux - x * uz;
            float vz = -y * ux;
            float cx = x * RADIUS;
            float cy = y * RADIUS;
            float cz = z * RADIUS;
            vert(vc, m, cx - ux * size - vx * size, cy - vy * size, cz - uz * size - vz * size, 0, 0, red, green, a);
            vert(vc, m, cx + ux * size - vx * size, cy - vy * size, cz + uz * size - vz * size, 1, 0, red, green, a);
            vert(vc, m, cx + ux * size + vx * size, cy + vy * size, cz + uz * size + vz * size, 1, 1, red, green, a);
            vert(vc, m, cx - ux * size + vx * size, cy + vy * size, cz - uz * size + vz * size, 0, 1, red, green, a);
        }
    }

    private static void vert(VertexConsumer vc, Matrix4f m, float x, float y, float z, float u, float v, int r,
                             int g, int a) {
        vc.vertex(m, x, y, z).texture(u, v).color(r, g, 255, a);
    }
}

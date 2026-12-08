package dev.anonvisual;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

import java.nio.file.Files;
import java.nio.file.Path;

/** Меч, нарисованный игроком в редакторе: хранит рисунок, текстуру и объёмную сетку, рисует в руке. */
public final class SwordPaint {
    private static final Identifier ID = Identifier.of("anonvisual", "dynamic/sword_paint");
    private static final SwordCanvas CANVAS = new SwordCanvas();

    private static NativeImageBackedTexture texture;
    private static SwordMesh mesh;
    private static boolean loaded;
    private static boolean dirty = true;

    private SwordPaint() {}

    public static SwordCanvas canvas() {
        load();
        return CANVAS;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("anonvisual").resolve("sword_paint.png");
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        try {
            Path file = file();
            if (Files.isRegularFile(file) && Files.size(file) < 100_000) {
                CANVAS.fromPng(Files.readAllBytes(file));
            }
        } catch (Exception ignored) {
            // нет файла или он испорчен: остаётся стальной меч по умолчанию
        }
    }

    /** Вызывается после каждой правки рисунка. */
    public static void changed() {
        dirty = true;
    }

    public static void save() {
        try {
            Path file = file();
            Files.createDirectories(file.getParent());
            Files.write(file, CANVAS.toPng());
        } catch (Exception ignored) {
            // не удалось сохранить: рисунок остаётся до выхода из игры
        }
    }

    /** Переносит рисунок в текстуру и обновляет объёмную сетку, если рисунок менялся. */
    public static Identifier texture() {
        load();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (texture == null) {
            texture = new NativeImageBackedTexture(new NativeImage(SwordCanvas.N, SwordCanvas.N, true));
            mc.getTextureManager().registerTexture(ID, texture);
            dirty = true;
        }
        if (dirty) {
            NativeImage image = texture.getImage();
            if (image != null) {
                for (int y = 0; y < SwordCanvas.N; y++) {
                    for (int x = 0; x < SwordCanvas.N; x++) image.setColorArgb(x, y, CANVAS.get(x, y));
                }
                texture.upload();
            }
            mesh = SwordMesh.build(CANVAS.px);
            dirty = false;
        }
        return ID;
    }

    /** Рисует меч в текущей системе координат (центр рисунка в нуле, единицы: блоки). */
    public static boolean draw(MatrixStack matrices, VertexConsumerProvider vcp, int light) {
        Identifier tex = texture();
        if (mesh == null || mesh.quads == 0) return false;
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityTranslucent(tex));
        MatrixStack.Entry e = matrices.peek();
        float[] v = mesh.verts;
        float[] n = mesh.normals;
        float[] uv = mesh.uvs;
        for (int q = 0; q < mesh.quads; q++) {
            for (int k = 0; k < 4; k++) {
                vc.vertex(e, v[q * 12 + k * 3], v[q * 12 + k * 3 + 1], v[q * 12 + k * 3 + 2])
                        .color(255, 255, 255, 255)
                        .texture(uv[q * 2], uv[q * 2 + 1])
                        .overlay(OverlayTexture.DEFAULT_UV)
                        .light(light)
                        .normal(e, n[q * 3], n[q * 3 + 1], n[q * 3 + 2]);
            }
        }
        return true;
    }
}

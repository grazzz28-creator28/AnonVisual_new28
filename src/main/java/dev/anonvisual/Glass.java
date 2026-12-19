package dev.anonvisual;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Defines;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.ShaderProgramKey;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** Отрисовка панелей Liquid Glass. */
public final class Glass {
    private static final ShaderProgramKey KEY = new ShaderProgramKey(
            Identifier.of("anonvisual", "core/glass"), VertexFormats.POSITION, Defines.EMPTY);
    private static SimpleFramebuffer copy;

    private Glass() {}

    /** Копирует уже нарисованный кадр, чтобы стекло могло его размыть. */
    public static void capture(DrawContext context) {
        context.draw();
        Framebuffer main = MinecraftClient.getInstance().getFramebuffer();
        int w = main.textureWidth;
        int h = main.textureHeight;
        if (copy == null) {
            copy = new SimpleFramebuffer(w, h, false);
            copy.setTexFilter(GL11.GL_LINEAR);
        } else if (copy.textureWidth != w || copy.textureHeight != h) {
            copy.resize(w, h);
            copy.setTexFilter(GL11.GL_LINEAR);
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.fbo);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.fbo);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        main.beginWrite(false);
    }

    public static void panel(DrawContext context, float x, float y, float w, float h, float radius, int tint, float tintAlpha) {
        draw(context, x, y, w, h, radius, tint, tintAlpha, true, 0.28f);
    }

    /** Панель со своим затемнением: чем меньше dim, тем прозрачнее. */
    public static void panel(DrawContext context, float x, float y, float w, float h, float radius,
                             int tint, float tintAlpha, float dim) {
        draw(context, x, y, w, h, radius, tint, tintAlpha, true, dim);
    }

    /** Подложка HUD: при включённом «чёрном стекле» тёмная, как меню. */
    public static void hud(DrawContext context, float x, float y, float w, float h, float radius,
                           int color, float tintAlpha, float dim) {
        if (Settings.on("customMenu.hudBlack")) panel(context, x, y, w, h, radius, 0x000000, 0.6f, Math.max(dim, 0.9f));
        else panel(context, x, y, w, h, radius, color, tintAlpha, dim);
    }

    public static void fill(DrawContext context, float x, float y, float w, float h, float radius, int color, float alpha) {
        draw(context, x, y, w, h, radius, color, alpha, false, 0f);
    }

    private static void draw(DrawContext context, float x, float y, float w, float h, float radius,
                             int color, float alpha, boolean glass, float dim) {
        if (copy == null) return;
        context.draw();
        MinecraftClient client = MinecraftClient.getInstance();
        float scale = (float) client.getWindow().getScaleFactor();
        float screenW = copy.textureWidth;
        float screenH = copy.textureHeight;

        ShaderProgram shader = RenderSystem.setShader(KEY);
        if (shader == null) return;
        RenderSystem.setShaderTexture(0, copy.getColorAttachment());
        shader.getUniformOrDefault("ScreenSize").set(screenW, screenH);
        // положение и размер на экране с учётом сдвига и масштаба матрицы
        Matrix4f m = context.getMatrices().peek().getPositionMatrix();
        Vector3f ctr = m.transformPosition(x + w / 2f, y + h / 2f, 0, new Vector3f());
        float zoomX = (float) Math.hypot(m.m00(), m.m01());
        float zoomY = (float) Math.hypot(m.m10(), m.m11());
        float angle = (float) Math.atan2(m.m01(), m.m00());
        shader.getUniformOrDefault("Rect").set(
                ctr.x * scale, screenH - ctr.y * scale,
                w * zoomX / 2f * scale, h * zoomY / 2f * scale);
        shader.getUniformOrDefault("Angle").set(angle);
        shader.getUniformOrDefault("Radius").set(radius * zoomX * scale);
        shader.getUniformOrDefault("Tint").set(
                (color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, alpha);
        shader.getUniformOrDefault("Glass").set(glass ? 1f : 0f);
        shader.getUniformOrDefault("PixelScale").set(scale);
        shader.getUniformOrDefault("Dim").set(dim);
        shader.getUniformOrDefault("Light").set(Theme.blend());

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();

        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION);
        b.vertex(m, x - 1, y - 1, 0);
        b.vertex(m, x - 1, y + h + 1, 0);
        b.vertex(m, x + w + 1, y + h + 1, 0);
        b.vertex(m, x + w + 1, y - 1, 0);
        BufferRenderer.drawWithGlobalProgram(b.end());

        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }
}

package dev.anonvisual;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Defines;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.ShaderProgramKey;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * MotionBlur: мягкое размытие мира при быстром повороте камеры.
 * Применяется до рисования рук, поэтому руки и предметы остаются чёткими.
 */
public final class MotionBlur {
    private static final ShaderProgramKey KEY = new ShaderProgramKey(
            Identifier.of("anonvisual", "core/motionblur"), VertexFormats.POSITION, Defines.EMPTY);
    private static final float MAX_SHIFT = 0.12f; // не больше 12% экрана за кадр
    private static final float EPSILON = 0.0006f;

    private static SimpleFramebuffer copy;
    private static boolean hasLast;
    private static float lastYaw, lastPitch, smoothX, smoothY;

    private MotionBlur() {}

    /** Вызывается после того, как мир нарисован, и до рук. */
    public static void apply(float yaw, float pitch) {
        if (!Extras.on("motionBlur")) {
            hasLast = false;
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) {
            hasLast = false;
            return;
        }
        if (!hasLast) {
            hasLast = true;
            lastYaw = yaw;
            lastPitch = pitch;
            smoothX = 0;
            smoothY = 0;
            return;
        }
        Framebuffer main = mc.getFramebuffer();
        int w = main.textureWidth;
        int h = main.textureHeight;
        float fov = mc.options.getFov().getValue() / Math.max(1f, Qol.zoomFactor());
        float[] shift = MotionMath.shift(yaw - lastYaw, pitch - lastPitch, fov, (float) w / h,
                Settings.get("motionBlur.strength"), MAX_SHIFT);
        lastYaw = yaw;
        lastPitch = pitch;
        smoothX = MotionMath.smooth(smoothX, shift[0], 0.6f);
        smoothY = MotionMath.smooth(smoothY, shift[1], 0.6f);
        if (Math.abs(smoothX) + Math.abs(smoothY) < EPSILON) return; // камера почти стоит: кадр не трогаем

        if (copy == null) {
            copy = new SimpleFramebuffer(w, h, false);
            copy.setTexFilter(GL11.GL_LINEAR);
        } else if (copy.textureWidth != w || copy.textureHeight != h) {
            copy.resize(w, h);
            copy.setTexFilter(GL11.GL_LINEAR);
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.fbo);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.fbo);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        main.beginWrite(false);

        ShaderProgram shader = RenderSystem.setShader(KEY);
        if (shader == null) return;
        RenderSystem.setShaderTexture(0, copy.getColorAttachment());
        shader.getUniformOrDefault("ScreenSize").set((float) w, (float) h);
        shader.getUniformOrDefault("Shift").set(smoothX, smoothY);
        shader.getUniformOrDefault("Samples").set((float) MotionMath.samples(Settings.getInt("motionBlur.quality")));

        // глубина не трогается: рисуем поверх, без смешивания
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION);
        b.vertex(-1f, -1f, 0f);
        b.vertex(1f, -1f, 0f);
        b.vertex(1f, 1f, 0f);
        b.vertex(-1f, 1f, 0f);
        BufferRenderer.drawWithGlobalProgram(b.end());
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
    }
}

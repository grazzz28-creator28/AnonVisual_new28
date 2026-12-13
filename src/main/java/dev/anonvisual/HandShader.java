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
 * HandShader: заливка или обводка рук вместе с предметами узором (магма, плазма, вихрь).
 * Сразу после рисования рук в буфере глубины остаются только они, по этой маске шейдер
 * и находит руку. Ничего, кроме кадра на твоём экране, не меняется.
 */
public final class HandShader {
    private static final ShaderProgramKey KEY = new ShaderProgramKey(
            Identifier.of("anonvisual", "core/handshader"), VertexFormats.POSITION, Defines.EMPTY);
    private static SimpleFramebuffer copy;

    private HandShader() {}

    /** Вызывается сразу после того, как игра нарисовала руки. */
    public static void apply() {
        if (!Extras.on("handShader")) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        // нож из Cosmetics заменяет меч: узор на него не ложится
        if (mc.player != null && CustomSword.isSword(mc.player.getMainHandStack())
                && Cosmetics.knifeIndex(mc.player) >= 0) return;

        // дорисовываем всё, что ждёт в очереди, чтобы рука точно попала в кадр
        mc.getBufferBuilders().getEntityVertexConsumers().draw();

        Framebuffer main = mc.getFramebuffer();
        int w = main.textureWidth;
        int h = main.textureHeight;
        if (copy == null) {
            copy = new SimpleFramebuffer(w, h, true);
        } else if (copy.textureWidth != w || copy.textureHeight != h) {
            copy.resize(w, h);
        }
        copy.setTexFilter(GL11.GL_NEAREST);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.fbo);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.fbo);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h,
                GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
        main.beginWrite(false);

        ShaderProgram shader = RenderSystem.setShader(KEY);
        if (shader == null) return;
        RenderSystem.setShaderTexture(0, copy.getColorAttachment());
        RenderSystem.setShaderTexture(1, copy.getDepthAttachment());

        int color = Settings.color("handShader");
        shader.getUniformOrDefault("ScreenSize").set((float) w, (float) h);
        shader.getUniformOrDefault("Tint").set((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f,
                (color & 255) / 255f, Settings.get("handShader.strength"));
        // время в секундах; остаток по модулю не даёт числу вырасти и потерять точность
        shader.getUniformOrDefault("Time").set((float) (System.nanoTime() / 1e9 % 3600 * Settings.get("handShader.speed")));
        shader.getUniformOrDefault("Pattern").set((float) Settings.getInt("handShader.pattern"));
        shader.getUniformOrDefault("Part").set((float) Settings.getInt("handShader.part"));
        shader.getUniformOrDefault("Thickness").set(Settings.get("handShader.thickness")
                * (float) mc.getWindow().getScaleFactor() / 2f);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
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
        RenderSystem.disableBlend();
    }
}

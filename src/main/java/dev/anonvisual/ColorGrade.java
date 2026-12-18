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
 * Saturation: цветокоррекция кадра игры (мир и руки, без интерфейса): вибрантность, насыщенность, контраст,
 * гамма, температура и оттенок. Меняется только картинка на твоём экране.
 */
public final class ColorGrade {
    private static final ShaderProgramKey KEY = new ShaderProgramKey(
            Identifier.of("anonvisual", "core/colorgrade"), VertexFormats.POSITION, Defines.EMPTY);
    private static SimpleFramebuffer copy;

    /** Готовые наборы: вибрантность, насыщенность, контраст, гамма, температура, оттенок. */
    private static final float[][] PRESETS = {
            null,
            {0.5f, 1.25f, 1.1f, 1.0f, 0.0f, 0.0f},   // Яркий
            {0.2f, 1.05f, 1.05f, 1.0f, 0.6f, 0.0f},  // Тёплый
            {0.2f, 1.0f, 1.05f, 1.0f, -0.6f, 0.0f},  // Холодный
            {-0.2f, 0.85f, 1.25f, 0.9f, 0.15f, 0.1f}, // Кино
            {0.0f, 0.0f, 1.15f, 1.0f, 0.0f, 0.0f},   // Чёрно-белый
            {0.8f, 1.5f, 1.2f, 1.1f, 0.0f, 0.0f},    // Неон
    };

    private ColorGrade() {}

    /** Вызывается сразу после рисования рук, до интерфейса. */
    public static void apply() {
        if (!Extras.on("colorGrade")) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        float vib = Settings.get("colorGrade.vibrance"), sat = Settings.get("colorGrade.saturation"),
                con = Settings.get("colorGrade.contrast"), gam = Settings.get("colorGrade.gamma"),
                temp = Settings.get("colorGrade.temperature"), tint = Settings.get("colorGrade.tint");
        int preset = Settings.getInt("colorGrade.preset");
        if (preset > 0 && preset < PRESETS.length) {
            float[] p = PRESETS[preset];
            vib = p[0];
            sat = p[1];
            con = p[2];
            gam = p[3];
            temp = p[4];
            tint = p[5];
        }
        if (Math.abs(vib) < 0.001f && Math.abs(sat - 1f) < 0.001f && Math.abs(con - 1f) < 0.001f
                && Math.abs(gam - 1f) < 0.001f && Math.abs(temp) < 0.001f && Math.abs(tint) < 0.001f) return;

        mc.getBufferBuilders().getEntityVertexConsumers().draw();
        Framebuffer main = mc.getFramebuffer();
        int w = main.textureWidth;
        int h = main.textureHeight;
        if (copy == null) {
            copy = new SimpleFramebuffer(w, h, false);
        } else if (copy.textureWidth != w || copy.textureHeight != h) {
            copy.resize(w, h);
        }
        copy.setTexFilter(GL11.GL_NEAREST);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.fbo);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.fbo);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        main.beginWrite(false);

        ShaderProgram shader = RenderSystem.setShader(KEY);
        if (shader == null) return;
        RenderSystem.setShaderTexture(0, copy.getColorAttachment());
        shader.getUniformOrDefault("ScreenSize").set((float) w, (float) h);
        shader.getUniformOrDefault("Vibrance").set(vib);
        shader.getUniformOrDefault("Saturation").set(sat);
        shader.getUniformOrDefault("Contrast").set(con);
        shader.getUniformOrDefault("Gamma").set(gam);
        shader.getUniformOrDefault("Temperature").set(temp);
        shader.getUniformOrDefault("TintShift").set(tint);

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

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
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Hands: визуальные эффекты рук. Режимы (заливка, шейдер, зеркало), свечение снаружи и внутри,
 * обводка и шлейф за рукой. Всё рисуется только в кадре на твоём экране.
 */
public final class HandFx {
    private static final ShaderProgramKey FX = new ShaderProgramKey(
            Identifier.of("anonvisual", "core/handfx"), VertexFormats.POSITION, Defines.EMPTY);
    private static final ShaderProgramKey TRAIL = new ShaderProgramKey(
            Identifier.of("anonvisual", "core/handtrail"), VertexFormats.POSITION, Defines.EMPTY);
    private static SimpleFramebuffer copy, trailA, trailB;
    private static long lastNs;
    private static float lastYaw, lastPitch;
    private static boolean haveCam, needReset = true;

    private HandFx() {}

    private static void quad() {
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION);
        b.vertex(-1f, -1f, 0f);
        b.vertex(1f, -1f, 0f);
        b.vertex(1f, 1f, 0f);
        b.vertex(-1f, 1f, 0f);
        BufferRenderer.drawWithGlobalProgram(b.end());
    }

    /** Вызывается сразу после того, как игра нарисовала руки. */
    public static void apply() {
        if (!Extras.on("handFx")) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        int mode = Settings.getInt("handFx.mode");
        float scale = (float) mc.getWindow().getScaleFactor() / 2f;
        float blur = Settings.get("handFx.glowBlur") * scale;
        float bright = Settings.get("handFx.glowBright");
        float inner = Settings.get("handFx.innerGlow");
        float outline = Settings.get("handFx.outline") * scale;
        boolean trail = Settings.on("handFx.trail");
        boolean glow = blur > 0.5f && bright > 0.001f;
        if (mode == 0 && inner < 0.001f && !glow && outline < 0.4f && !trail) return;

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
        if (trail) {
            if (trailA == null) {
                trailA = new SimpleFramebuffer(w, h, false);
                trailB = new SimpleFramebuffer(w, h, false);
                needReset = true;
            } else if (trailA.textureWidth != w || trailA.textureHeight != h) {
                trailA.resize(w, h);
                trailB.resize(w, h);
                needReset = true;
            }
            trailA.setTexFilter(GL11.GL_LINEAR);
            trailB.setTexFilter(GL11.GL_LINEAR);
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.fbo);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.fbo);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h,
                GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
        main.beginWrite(false);

        long now = System.nanoTime();
        float dt = lastNs == 0 ? 0.016f : MathHelper.clamp((now - lastNs) / 1e9f, 0.001f, 0.1f);
        lastNs = now;
        float time = (float) (now / 1e9 % 3600 * Settings.get("handFx.speed"));
        int color = Settings.color("handFx");
        float cr = (color >> 16 & 255) / 255f, cg = (color >> 8 & 255) / 255f, cb = (color & 255) / 255f;

        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();

        if (trail) {
            float yaw = mc.gameRenderer.getCamera().getYaw();
            float pitch = mc.gameRenderer.getCamera().getPitch();
            float dyaw = haveCam ? MathHelper.wrapDegrees(yaw - lastYaw) : 0f;
            float dpitch = haveCam ? pitch - lastPitch : 0f;
            lastYaw = yaw;
            lastPitch = pitch;
            haveCam = true;
            float fov = mc.options.getFov().getValue();
            float aspect = (float) w / h;
            float cam = Settings.get("handFx.camTrail");
            float sx = dyaw / (fov * aspect) * cam;
            float sy = -dpitch / fov * cam;
            ShaderProgram st = RenderSystem.setShader(TRAIL);
            if (st != null) {
                trailB.beginWrite(true);
                RenderSystem.disableBlend();
                RenderSystem.setShaderTexture(0, copy.getColorAttachment());
                RenderSystem.setShaderTexture(1, copy.getDepthAttachment());
                RenderSystem.setShaderTexture(2, trailA.getColorAttachment());
                st.getUniformOrDefault("ScreenSize").set((float) w, (float) h);
                st.getUniformOrDefault("Tint").set(cr, cg, cb, 1f);
                st.getUniformOrDefault("Time").set(time);
                st.getUniformOrDefault("Dt").set(dt);
                st.getUniformOrDefault("Fade").set(Settings.get("handFx.fade"));
                st.getUniformOrDefault("Lift").set(Settings.get("handFx.lift"));
                st.getUniformOrDefault("Sway").set(Settings.get("handFx.sway"));
                st.getUniformOrDefault("Turb").set(Settings.get("handFx.turb"));
                st.getUniformOrDefault("CamShift").set(sx, sy);
                st.getUniformOrDefault("Reset").set(needReset ? 1f : 0f);
                quad();
                needReset = false;
                SimpleFramebuffer t = trailA;
                trailA = trailB;
                trailB = t;
                main.beginWrite(false);
            }
        } else {
            needReset = true;
            haveCam = false;
        }

        ShaderProgram shader = RenderSystem.setShader(FX);
        if (shader != null) {
            RenderSystem.setShaderTexture(0, copy.getColorAttachment());
            RenderSystem.setShaderTexture(1, copy.getDepthAttachment());
            RenderSystem.setShaderTexture(2, trail ? trailA.getColorAttachment() : copy.getColorAttachment());
            shader.getUniformOrDefault("ScreenSize").set((float) w, (float) h);
            shader.getUniformOrDefault("Tint").set(cr, cg, cb, Settings.get("handFx.strength"));
            shader.getUniformOrDefault("Time").set(time);
            shader.getUniformOrDefault("Pattern").set((float) Settings.getInt("handFx.pattern"));
            shader.getUniformOrDefault("Mode").set((float) mode);
            shader.getUniformOrDefault("GlowBlur").set(glow ? blur : 0f);
            shader.getUniformOrDefault("GlowBright").set(bright);
            shader.getUniformOrDefault("InnerGlow").set(inner);
            shader.getUniformOrDefault("Outline").set(outline);
            shader.getUniformOrDefault("TrailOn").set(trail ? 1f : 0f);
            shader.getUniformOrDefault("Flicker").set(Settings.get("handFx.flicker"));
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            quad();
        }
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }
}

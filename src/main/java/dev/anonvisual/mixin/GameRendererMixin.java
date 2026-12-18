package dev.anonvisual.mixin;

import dev.anonvisual.AspectMath;
import dev.anonvisual.ColorGrade;
import dev.anonvisual.Extras;
import dev.anonvisual.HandFx;
import dev.anonvisual.HandShader;
import dev.anonvisual.MotionBlur;
import dev.anonvisual.NoRender;
import dev.anonvisual.Qol;
import dev.anonvisual.Settings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Приближение, а также тряска от урона и анимация тотема из NoRender. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void anonvisual$zoom(Camera camera, float tickDelta, boolean changingFov,
                                 CallbackInfoReturnable<Float> cir) {
        // changingFov = false используется для рук: их не приближаем
        if (!changingFov) return;
        float factor = Qol.zoomFactor();
        if (factor > 1f) cir.setReturnValue(cir.getReturnValueF() / factor);
    }

    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"), cancellable = true, require = 0)
    private void anonvisual$aspect(float fovDegrees, CallbackInfoReturnable<Matrix4f> cir) {
        if (!Extras.on("aspectRatio")) return;
        Window window = MinecraftClient.getInstance().getWindow();
        float k = AspectMath.factor(window.getFramebufferWidth(), window.getFramebufferHeight(),
                Settings.getInt("aspectRatio.ratio"));
        Matrix4f matrix = cir.getReturnValue();
        // m00 отвечает за ширину: меняем только её, высота и глубина не трогаются
        cir.setReturnValue(matrix.m00(matrix.m00() * k));
    }

    // после мира и до рук: размытие не касается рук и предметов
    @Inject(method = "renderHand", at = @At("HEAD"), require = 0)
    private void anonvisual$motionBlur(Camera camera, float tickDelta, Matrix4f matrix, CallbackInfo ci) {
        MotionBlur.apply(camera.getYaw(), camera.getPitch());
    }

    // сразу после рук: в буфере глубины остались только они
    @Inject(method = "renderHand", at = @At("RETURN"), require = 0)
    private void anonvisual$handShader(Camera camera, float tickDelta, Matrix4f matrix, CallbackInfo ci) {
        HandFx.apply();
        HandShader.apply();
        ColorGrade.apply();
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$noTilt(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (NoRender.hides("hurtCam")) ci.cancel();
    }

    @Inject(method = "showFloatingItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$noTotem(ItemStack floatingItem, CallbackInfo ci) {
        if (NoRender.hides("totem")) ci.cancel();
    }
}

package dev.anonvisual.mixin;

import dev.anonvisual.Extras;
import dev.anonvisual.SmoothUi;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Плавный F5: камера отъезжает от головы и возвращается, а не прыгает. */
@Mixin(Camera.class)
public class SmoothCameraMixin {
    @ModifyVariable(method = "update", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private boolean anonvisual$third(boolean third) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Extras.on("smoothF5") || mc.player == null || mc.getCameraEntity() != mc.player) return third;
        double f = SmoothUi.camera(third);
        return third || f > 0.003;
    }

    @Inject(method = "clipToSpace", at = @At("RETURN"), cancellable = true, require = 0)
    private void anonvisual$distance(float desired, CallbackInfoReturnable<Float> cir) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Extras.on("smoothF5") || mc.player == null || mc.getCameraEntity() != mc.player) return;
        cir.setReturnValue((float) (cir.getReturnValueF() * SmoothUi.cameraFactor()));
    }
}

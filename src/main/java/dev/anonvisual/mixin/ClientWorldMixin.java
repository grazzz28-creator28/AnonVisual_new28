package dev.anonvisual.mixin;

import dev.anonvisual.AnonVisual;
import dev.anonvisual.Settings;
import dev.anonvisual.Sky;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Своё небо, облака и звёзды. */
@Mixin(ClientWorld.class)
public class ClientWorldMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void anonvisual$sky(Vec3d cameraPos, float tickDelta, CallbackInfoReturnable<Integer> cir) {
        if (AnonVisual.config.sky) {
            cir.setReturnValue(cir.getReturnValue() & 0xFF000000 | Sky.skyColor());
        }
    }

    @Inject(method = "getCloudsColor", at = @At("RETURN"), cancellable = true)
    private void anonvisual$clouds(float tickDelta, CallbackInfoReturnable<Integer> cir) {
        if (AnonVisual.config.clouds) {
            cir.setReturnValue(cir.getReturnValue() & 0xFF000000 | Sky.cloudColor());
        }
    }

    @Inject(method = "getStarBrightness", at = @At("RETURN"), cancellable = true)
    private void anonvisual$stars(float tickDelta, CallbackInfoReturnable<Float> cir) {
        if (AnonVisual.config.stars) {
            cir.setReturnValue(Math.max(cir.getReturnValue(), Settings.get("stars.brightness")));
        }
    }
}

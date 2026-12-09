package dev.anonvisual.mixin;

import dev.anonvisual.SkyDome;
import net.minecraft.client.render.Fog;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Узор своего неба рисуется после солнца, луны и звёзд. */
@Mixin(SkyRendering.class)
public class SkyRenderingMixin {
    @Inject(method = "renderCelestialBodies", at = @At("TAIL"), require = 0)
    private void anonvisual$pattern(MatrixStack matrices, VertexConsumerProvider.Immediate vertexConsumers, float rot,
                                    int phase, float alpha, float starBrightness, Fog fog, CallbackInfo ci) {
        SkyDome.render(matrices, vertexConsumers);
    }
}

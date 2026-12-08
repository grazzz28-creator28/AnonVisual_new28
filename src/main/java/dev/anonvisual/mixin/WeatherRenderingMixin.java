package dev.anonvisual.mixin;

import dev.anonvisual.NoRender;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WeatherRendering;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Не рисует падающие дождь и снег; звук и сама погода остаются. */
@Mixin(WeatherRendering.class)
public class WeatherRenderingMixin {
    @Inject(method = "renderPrecipitation(Lnet/minecraft/world/World;Lnet/minecraft/client/render/VertexConsumerProvider;IFLnet/minecraft/util/math/Vec3d;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$noRain(World world, VertexConsumerProvider vertexConsumers, int ticks, float delta,
                                   Vec3d pos, CallbackInfo ci) {
        if (NoRender.hides("weather")) ci.cancel();
    }
}

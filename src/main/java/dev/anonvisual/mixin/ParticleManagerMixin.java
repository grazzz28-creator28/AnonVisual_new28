package dev.anonvisual.mixin;

import dev.anonvisual.NoRender;
import net.minecraft.block.BlockState;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Не создаёт те частицы, которые отключил игрок. */
@Mixin(ParticleManager.class)
public class ParticleManagerMixin {
    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$filter(ParticleEffect parameters, double x, double y, double z, double velocityX,
                                   double velocityY, double velocityZ, CallbackInfoReturnable<Particle> cir) {
        if (NoRender.hidesParticle(parameters.getType())) cir.setReturnValue(null);
    }

    // осколки блоков создаются отдельными методами
    @Inject(method = "addBlockBreakParticles", at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$broken(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (NoRender.hides("pBlock")) ci.cancel();
    }

    @Inject(method = "addBlockBreakingParticles", at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$breaking(BlockPos pos, Direction direction, CallbackInfo ci) {
        if (NoRender.hides("pBlock")) ci.cancel();
    }
}

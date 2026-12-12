package dev.anonvisual.mixin;

import dev.anonvisual.Emotes;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Эмоции: меняют позу частей тела после обычного расчёта. */
@Mixin(PlayerEntityModel.class)
public abstract class PlayerEntityModelMixin {
    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)V",
            at = @At("RETURN"), require = 0)
    private void anonvisual$emote(PlayerEntityRenderState state, CallbackInfo ci) {
        Emotes.apply((PlayerEntityModel) (Object) this, state);
    }
}

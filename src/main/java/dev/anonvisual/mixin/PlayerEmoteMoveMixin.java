package dev.anonvisual.mixin;

import dev.anonvisual.Emotes;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Эмоции: визуально сдвигает модель игрока (шаги, бег по кругу), не меняя его настоящую позицию. */
@Mixin(LivingEntityRenderer.class)
public abstract class PlayerEmoteMoveMixin {
    private static final String RENDER = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;"
            + "Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V";

    @Inject(method = RENDER, at = @At("HEAD"), require = 0)
    private void anonvisual$emoteMoveIn(LivingEntityRenderState state, MatrixStack matrices, VertexConsumerProvider vcp,
                                        int light, CallbackInfo ci) {
        matrices.push();
        matrices.translate(Emotes.offsetX(state), 0.0, Emotes.offsetZ(state));
    }

    @Inject(method = RENDER, at = @At("RETURN"), require = 0)
    private void anonvisual$emoteMoveOut(LivingEntityRenderState state, MatrixStack matrices, VertexConsumerProvider vcp,
                                         int light, CallbackInfo ci) {
        matrices.pop();
    }
}

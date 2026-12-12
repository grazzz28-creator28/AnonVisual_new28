package dev.anonvisual.mixin;

import dev.anonvisual.CustomModels;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CustomModels: прячет обычное тело игрока и добавляет слой, который рисует 3D-персонажа.
 * Броня, предметы в руках и ник рисуются как раньше.
 */
@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin extends LivingEntityRenderer<AbstractClientPlayerEntity, PlayerEntityRenderState, PlayerEntityModel> {
    protected PlayerEntityRendererMixin(EntityRendererFactory.Context ctx, PlayerEntityModel model, float shadowRadius) {
        super(ctx, model, shadowRadius);
    }

    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void anonvisual$addLayer(EntityRendererFactory.Context ctx, boolean slim, CallbackInfo ci) {
        this.addFeature(new FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel>(
                (FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel>) (Object) this) {
            @Override
            public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                               PlayerEntityRenderState state, float limbAngle, float limbDistance) {
                // у слоёв последние два числа это поворот головы и наклон, а не шаг, поэтому шаг берём из состояния
                CustomModels.render(state, matrices, vertexConsumers, light, state.limbFrequency, state.limbAmplitudeMultiplier);
            }
        });
        this.addFeature(new dev.anonvisual.CosmeticsLayer(
                (FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel>) (Object) this));
        this.addFeature(new dev.anonvisual.SwordLayer(
                (FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel>) (Object) this));
    }

    @Inject(method = "updateRenderState(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V",
            at = @At("RETURN"), require = 0)
    private void anonvisual$mark(AbstractClientPlayerEntity player, PlayerEntityRenderState state, float tickDelta, CallbackInfo ci) {
        CustomModels.mark(player, state);
        dev.anonvisual.Friends.tag(player, state);
        dev.anonvisual.Cosmetics.mark(player, state);
        dev.anonvisual.CustomSword.mark(player, state);
    }
}

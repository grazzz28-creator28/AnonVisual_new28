package dev.anonvisual.mixin;

import dev.anonvisual.Extras;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Item Physic: предметы на земле не крутятся и не парят, а лежат плашмя, каждый под своим углом.
 * Возраст в состоянии обнуляется (нет вращения и покачивания), а предмет кладётся на бок.
 */
@Mixin(ItemEntityRenderer.class)
public class ItemPhysicsMixin {
    private static final String RENDER = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;"
            + "Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V";
    private boolean anonvisual$pushed;

    @Inject(method = RENDER, at = @At("HEAD"), require = 0)
    private void anonvisual$lay(ItemEntityRenderState state, MatrixStack matrices, VertexConsumerProvider vcp, int light, CallbackInfo ci) {
        anonvisual$pushed = Extras.on("itemPhysics");
        if (!anonvisual$pushed) return;
        state.age = 0f;
        // стандартный сдвиг вверх при age = 0 вычисляется внутри; сносим его, чтобы предмет лёг на землю
        float lift = (float) (Math.sin(state.uniqueOffset) * 0.1 + 0.1) + 0.0625f;
        matrices.push();
        matrices.translate(0f, 0.07f, -lift);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90f));
    }

    @Inject(method = RENDER, at = @At("RETURN"), require = 0)
    private void anonvisual$done(ItemEntityRenderState state, MatrixStack matrices, VertexConsumerProvider vcp, int light, CallbackInfo ci) {
        if (anonvisual$pushed) matrices.pop();
        anonvisual$pushed = false;
    }
}

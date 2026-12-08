package dev.anonvisual.mixin;

import dev.anonvisual.CustomSword;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ModelTransformationMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CustomSword от первого лица: вместо плоского меча рисуется 3D-модель. */
@Mixin(HeldItemRenderer.class)
public class HeldSwordMixin {
    @Inject(method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$sword(LivingEntity entity, ItemStack stack, ModelTransformationMode mode, boolean left,
                                  MatrixStack matrices, VertexConsumerProvider vcp, int light, CallbackInfo ci) {
        if (CustomSword.drawFirstPerson(entity, stack, left, matrices, vcp, light)) ci.cancel();
    }
}

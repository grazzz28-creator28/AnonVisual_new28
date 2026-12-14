package dev.anonvisual.mixin;

import dev.anonvisual.AnonVisual;
import dev.anonvisual.Extras;
import dev.anonvisual.NoRender;
import dev.anonvisual.Settings;
import dev.anonvisual.SwingMath;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ShieldItem;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Положение рук и предметов, низкий щит и анимации удара в виде от первого лица. */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    // был ли сдвиг в этом вызове: чтобы push и pop всегда были парными
    @Unique
    private boolean anonvisual$pushed;

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void anonvisual$before(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                                   float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                                   VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        anonvisual$pushed = false;
        boolean main = hand == Hand.MAIN_HAND;
        Arm arm = main ? player.getMainArm() : player.getMainArm().getOpposite();
        float side = arm == Arm.RIGHT ? 1f : -1f;

        boolean custom = AnonVisual.config.hands;
        float drop = item.getItem() instanceof ShieldItem ? NoRender.shieldDrop() : 0f;
        float[] swing = Extras.on("swing") && swingProgress > 0f
                ? SwingMath.pose(Settings.getInt("swing.view"), swingProgress, Settings.get("swing.power"), side)
                : null;
        if (!custom && drop <= 0f && swing == null) return;

        // точка, вокруг которой рука вращается и увеличивается
        float px = 0.56f * side;
        float py = -0.52f;
        float pz = -0.72f;

        float size = 1f, x = 0f, y = -drop, z = 0f, rotX = 0f, rotY = 0f, rotZ = 0f;
        if (custom) {
            // если включено «Обе руки одинаково», вторая берёт настройки основной
            String p = main || Settings.on("hands.link") ? "hands.main" : "hands.off";
            size = Settings.get(p + "Size");
            x += Settings.get(p + "X") * side;
            y += Settings.get(p + "Y");
            z -= Settings.get(p + "Z"); // плюс в меню = дальше от глаз
            rotX = Settings.get(p + "RotX");
            rotY = Settings.get(p + "RotY") * side;
            rotZ = Settings.get(p + "RotZ") * side;
        }
        if (swing != null) {
            x += swing[0];
            y += swing[1];
            z += swing[2];
            rotX += swing[3];
            rotY += swing[4];
            rotZ += swing[5];
        }

        matrices.push();
        anonvisual$pushed = true;
        matrices.translate(px + x, py + y, pz + z);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rotX));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rotY));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rotZ));
        matrices.scale(size, size, size);
        matrices.translate(-px, -py, -pz);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void anonvisual$after(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                                  float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                                  VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        if (anonvisual$pushed) {
            matrices.pop();
            anonvisual$pushed = false;
        }
    }
}

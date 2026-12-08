package dev.anonvisual.mixin;

import dev.anonvisual.NoRender;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Опускает или убирает огонь перед глазами. */
@Mixin(InGameOverlayRenderer.class)
public class InGameOverlayRendererMixin {
    @Unique
    private static boolean anonvisual$lowered;

    @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private static void anonvisual$fireDown(MatrixStack matrices, VertexConsumerProvider vertexConsumers,
                                            CallbackInfo ci) {
        anonvisual$lowered = false;
        int mode = NoRender.fire();
        if (mode == 3) {
            ci.cancel();
        } else if (mode > 0) {
            matrices.push();
            matrices.translate(0f, mode == 2 ? -0.34f : -0.2f, 0f);
            anonvisual$lowered = true;
        }
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"), require = 0)
    private static void anonvisual$fireRestore(MatrixStack matrices, VertexConsumerProvider vertexConsumers,
                                               CallbackInfo ci) {
        if (anonvisual$lowered) {
            matrices.pop();
            anonvisual$lowered = false;
        }
    }
}

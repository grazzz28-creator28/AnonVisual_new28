package dev.anonvisual.mixin;

import dev.anonvisual.AnonVisual;
import dev.anonvisual.Island;
import dev.anonvisual.NoRender;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.BossBarHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Опускает полоски боссов, чтобы их не закрывала верхняя плашка. */
@Mixin(BossBarHud.class)
public class BossBarHudMixin {
    @Unique
    private boolean anonvisual$moved;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void anonvisual$down(DrawContext context, CallbackInfo ci) {
        if (NoRender.hides("boss")) {
            anonvisual$moved = false;
            ci.cancel();
            return;
        }
        anonvisual$moved = AnonVisual.config.island;
        if (anonvisual$moved) {
            context.getMatrices().push();
            context.getMatrices().translate(0, Island.Y + Island.H, 0);
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void anonvisual$restore(DrawContext context, CallbackInfo ci) {
        if (anonvisual$moved) context.getMatrices().pop();
    }
}

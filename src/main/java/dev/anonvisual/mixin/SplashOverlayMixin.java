package dev.anonvisual.mixin;

import dev.anonvisual.SplashFx;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Своя заставка загрузки поверх красного экрана Mojang. */
@Mixin(SplashOverlay.class)
public abstract class SplashOverlayMixin {
    @Inject(method = "render(Lnet/minecraft/client/gui/DrawContext;IIF)V", at = @At("RETURN"), require = 0)
    private void anonvisual$splash(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        try {
            SplashFx.draw(context, this);
        } catch (Throwable ignored) {
        }
    }
}

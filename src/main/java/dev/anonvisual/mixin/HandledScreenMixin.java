package dev.anonvisual.mixin;

import dev.anonvisual.CustomInventory;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Светлые надписи для окон с CustomInventory (сундук, бочка, шалкер). */
@Mixin(HandledScreen.class)
public class HandledScreenMixin {
    @Inject(method = "drawForeground", at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$titles(DrawContext context, int mouseX, int mouseY, CallbackInfo ci) {
        HandledScreen<?> screen = (HandledScreen<?>) (Object) this;
        if (!CustomInventory.supportsTitles(screen)) return;
        CustomInventory.titles(context, screen, true);
        ci.cancel();
    }
}

package dev.anonvisual.mixin;

import dev.anonvisual.CustomInventory;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.CraftingScreen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CustomInventory для сундуков, бочек и шалкеров. */
@Mixin({GenericContainerScreen.class, ShulkerBoxScreen.class, CraftingScreen.class})
public class ContainerScreenMixin {
    @Inject(method = "drawBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$background(DrawContext context, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        HandledScreen<?> screen = (HandledScreen<?>) (Object) this;
        if (!CustomInventory.background(context, screen)) return;
        if (screen instanceof CraftingScreen) CustomInventory.craftingExtras(context, screen);
        ci.cancel();
    }
}

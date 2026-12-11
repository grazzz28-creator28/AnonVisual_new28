package dev.anonvisual.mixin;

import dev.anonvisual.CustomInventory;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CustomInventory для окна инвентаря. */
@Mixin(InventoryScreen.class)
public class InventoryScreenMixin {
    @Inject(method = "drawBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$background(DrawContext context, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        HandledScreen<?> screen = (HandledScreen<?>) (Object) this;
        if (!CustomInventory.background(context, screen)) return;
        CustomInventory.inventoryExtras(context, screen);
        HandledScreenAccess a = (HandledScreenAccess) screen;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            int x = a.anonvisual$x();
            int y = a.anonvisual$y();
            // фигура игрока, как в обычном окне
            try {
                InventoryScreen.drawEntity(context, x + 26, y + 8, x + 75, y + 78, 30, 0.0625F,
                        mouseX, mouseY, mc.player);
            } catch (Throwable ignored) {
            }
        }
        ci.cancel();
    }

    @Inject(method = "drawForeground", at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$title(DrawContext context, int mouseX, int mouseY, CallbackInfo ci) {
        HandledScreen<?> screen = (HandledScreen<?>) (Object) this;
        if (!CustomInventory.supports(screen)) return;
        CustomInventory.titles(context, screen, false);
        ci.cancel();
    }
}

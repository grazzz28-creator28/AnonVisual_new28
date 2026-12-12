package dev.anonvisual.mixin;

import dev.anonvisual.MenuSwap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Подменяет главный экран, список серверов и список миров на экраны мода. */
@Mixin(MinecraftClient.class)
public abstract class ScreenSwapMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true, require = 0)
    private Screen anonvisual$swap(Screen screen) {
        return MenuSwap.swap(screen);
    }
}

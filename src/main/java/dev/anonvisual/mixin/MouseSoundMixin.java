package dev.anonvisual.mixin;

import dev.anonvisual.CreamyKey;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CreamyKey: звук на каждое нажатие кнопки мыши. */
@Mixin(Mouse.class)
public class MouseSoundMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"), require = 0)
    private void anonvisual$button(long window, int button, int action, int mods, CallbackInfo ci) {
        CreamyKey.onMouse(button, action);
    }
}

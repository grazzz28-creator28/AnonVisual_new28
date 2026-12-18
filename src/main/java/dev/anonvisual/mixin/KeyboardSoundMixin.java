package dev.anonvisual.mixin;

import dev.anonvisual.CreamyKey;
import net.minecraft.client.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CreamyKey: звук на каждое нажатие клавиши. */
@Mixin(Keyboard.class)
public class KeyboardSoundMixin {
    @Inject(method = "onKey", at = @At("HEAD"), require = 0)
    private void anonvisual$key(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        CreamyKey.onKey(key, action);
    }
}

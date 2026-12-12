package dev.anonvisual.mixin;

import dev.anonvisual.FreeLook;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** При свободном осмотре мышь вертит камеру, а не игрока. */
@Mixin(Entity.class)
public class FreeLookEntityMixin {
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$freeLook(double dx, double dy, CallbackInfo ci) {
        if (FreeLook.active() && (Object) this == MinecraftClient.getInstance().player) {
            FreeLook.rotate(dx, dy);
            ci.cancel();
        }
    }
}

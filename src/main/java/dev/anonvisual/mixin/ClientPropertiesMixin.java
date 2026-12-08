package dev.anonvisual.mixin;

import dev.anonvisual.AnonVisual;
import dev.anonvisual.Settings;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Своё время суток: меняется только картинка у игрока. */
@Mixin(ClientWorld.Properties.class)
public class ClientPropertiesMixin {
    @Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true)
    private void anonvisual$time(CallbackInfoReturnable<Long> cir) {
        if (AnonVisual.config != null && AnonVisual.config.dayTime) {
            // в игре 0 тиков соответствует 6:00, 1000 тиков равны одному часу
            cir.setReturnValue((Settings.getInt("dayTime.hour") + 18) % 24 * 1000L);
        }
    }
}

package dev.anonvisual.mixin;

import dev.anonvisual.FullBright;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Закрашивает карту освещения белым: все блоки и существа получают полный свет.
 * Когда функция выключена, игра сама пересчитывает карту уже на следующем тике.
 */
@Mixin(LightmapTextureManager.class)
public class LightmapTextureManagerMixin {
    @Shadow
    @Final
    private SimpleFramebuffer lightmapFramebuffer;

    @Inject(method = "update", at = @At("RETURN"), require = 0)
    private void anonvisual$fullBright(float delta, CallbackInfo ci) {
        if (!FullBright.active()) return;
        lightmapFramebuffer.setClearColor(1f, 1f, 1f, 1f);
        lightmapFramebuffer.clear();
        // очистка меняет область рисования, поэтому возвращаем основной буфер
        MinecraftClient.getInstance().getFramebuffer().beginWrite(true);
    }
}

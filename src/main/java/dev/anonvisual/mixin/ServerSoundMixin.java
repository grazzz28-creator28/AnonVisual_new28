package dev.anonvisual.mixin;

import dev.anonvisual.Sounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sounds: по звуку удара от сервера понимаем, был ли это крит, и заглушаем родной звук. */
@Mixin(ClientPlayNetworkHandler.class)
public class ServerSoundMixin {
    @Inject(method = "onPlaySound", at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$attackSound(PlaySoundS2CPacket packet, CallbackInfo ci) {
        // пакет сначала приходит в сетевом потоке и потом повторно в основном: работаем только во втором
        if (!MinecraftClient.getInstance().isOnThread()) return;
        boolean mute = packet.getSound().getKey().map(key -> Sounds.onServerSound(key.getValue())).orElse(false);
        if (mute) ci.cancel();
    }
}

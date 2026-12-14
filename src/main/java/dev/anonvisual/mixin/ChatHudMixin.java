package dev.anonvisual.mixin;

import dev.anonvisual.Extras;
import dev.anonvisual.SmoothUi;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.MessageIndicator;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Плавный чат: новые строки мягко поднимаются, при открытии чат выезжает. */
@Mixin(ChatHud.class)
public class ChatHudMixin {
    @Inject(method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
            at = @At("HEAD"), require = 0)
    private void anonvisual$added(Text message, MessageSignatureData signature, MessageIndicator indicator, CallbackInfo ci) {
        SmoothUi.chatMessage();
    }

    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void anonvisual$begin(DrawContext context, int tick, int mouseX, int mouseY, boolean focused, CallbackInfo ci) {
        context.getMatrices().push();
        if (Extras.on("smoothChat")) context.getMatrices().translate(0f, (float) SmoothUi.chatOffset(focused), 0f);
    }

    @Inject(method = "render", at = @At("RETURN"), require = 0)
    private void anonvisual$end(DrawContext context, int tick, int mouseX, int mouseY, boolean focused, CallbackInfo ci) {
        context.getMatrices().pop();
    }
}

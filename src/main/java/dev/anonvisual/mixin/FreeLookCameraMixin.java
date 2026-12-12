package dev.anonvisual.mixin;

import dev.anonvisual.FreeLook;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Камера смотрит туда, куда её повернули при свободном осмотре. */
@Mixin(Camera.class)
public class FreeLookCameraMixin {
    @ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private float anonvisual$yaw(float yaw) {
        return own() ? FreeLook.yaw() : yaw;
    }

    @ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
    private float anonvisual$pitch(float pitch) {
        return own() ? FreeLook.pitch() : pitch;
    }

    private static boolean own() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return FreeLook.active() && mc.player != null && mc.getCameraEntity() == mc.player;
    }
}

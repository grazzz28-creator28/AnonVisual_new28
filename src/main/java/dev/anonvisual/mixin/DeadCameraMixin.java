package dev.anonvisual.mixin;

import dev.anonvisual.DeadEffect;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** DeadEffect: поднимает камеру после смерти. */
@Mixin(Camera.class)
public abstract class DeadCameraMixin {
    @Shadow protected abstract void setPos(double x, double y, double z);
    @Shadow public abstract Vec3d getPos();
    @Shadow public abstract float getYaw();
    @Shadow public abstract float getPitch();
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("RETURN"), require = 0)
    private void anonvisual$dead(BlockView area, Entity focused, boolean thirdPerson, boolean inverted, float tickDelta, CallbackInfo ci) {
        double lift = DeadEffect.lift();
        if (lift <= 0) return;
        Vec3d p = getPos();
        setPos(p.x, p.y + lift, p.z);
        float k = DeadEffect.lookDown();
        if (k > 0f) {
            float pitch = getPitch();
            setRotation(getYaw(), pitch + (80f - pitch) * k);
        }
    }
}

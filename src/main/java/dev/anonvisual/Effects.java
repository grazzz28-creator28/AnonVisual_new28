package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.entity.Entity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;

public final class Effects {
    private static boolean wasOnGround = true;
    private static long lastBlockHit;

    private Effects() {}

    public static void register() {
        // эффекты у цели при ударе (видны только тебе)
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && AnonVisual.config.hitParticles) SmoothFx.hit(entity);
            return ActionResult.PASS;
        });

        // вспышка на той стороне блока, по которой ударили
        AttackBlockCallback.EVENT.register((player, world, hand, pos, side) -> {
            long now = System.currentTimeMillis();
            // пауза не даёт эффектам идти сплошным потоком, если удары идут подряд
            if (world.isClient && !player.isSpectator() && AnonVisual.config.hitParticles
                    && Settings.on("hitParticles.blocks") && now - lastBlockHit >= 150) {
                lastBlockHit = now;
                // точка чуть снаружи грани
                SmoothFx.hitBlock(pos.getX() + 0.5 + side.getOffsetX() * 0.6,
                        pos.getY() + 0.5 + side.getOffsetY() * 0.6,
                        pos.getZ() + 0.5 + side.getOffsetZ() * 0.6);
            }
            return ActionResult.PASS;
        });

        // круг при прыжке
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || mc.world == null || mc.isPaused()) return;
            boolean onGround = mc.player.isOnGround();
            if (AnonVisual.config.jumpRing && wasOnGround && !onGround && mc.player.getVelocity().y > 0.1) {
                SmoothFx.jumpRing(mc.player.getX(), mc.player.prevY + 0.05, mc.player.getZ(), mc.player.getYaw());
            }
            wasOnGround = onGround;
        });

        // цветной контур блока под прицелом
        WorldRenderEvents.BLOCK_OUTLINE.register((context, outline) -> {
            if (!AnonVisual.config.blockOutline) return true;
            if (context.consumers() == null || context.matrixStack() == null) return true;
            BlockPos pos = outline.blockPos();
            Entity entity = outline.entity();
            VoxelShape shape = outline.blockState().getOutlineShape(context.world(), pos, ShapeContext.of(entity));
            VertexRendering.drawOutline(context.matrixStack(),
                    context.consumers().getBuffer(RenderLayer.getLines()), shape,
                    pos.getX() - outline.cameraX(),
                    pos.getY() - outline.cameraY(),
                    pos.getZ() - outline.cameraZ(),
                    Math.round(Settings.get("blockOutline.alpha") * 255) << 24 | Settings.color("blockOutline"));
            return false;
        });
    }
}

package dev.anonvisual;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;

import java.util.UUID;

/** Тело манекена. Существует только в твоей игре, сервер о нём не знает. */
final class DummyEntity extends OtherClientPlayerEntity {
    DummyEntity(ClientWorld world) {
        super(world, new GameProfile(UUID.randomUUID(), "FakePlayer"));
        // внешние слои скина: шапка, куртка, рукава, штанины
        getDataTracker().set(PLAYER_MODEL_PARTS, (byte) 127);
    }

    @Override
    public SkinTextures getSkinTextures() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (Settings.on("fakePlayer.skin") && mc.player != null) return mc.player.getSkinTextures();
        return super.getSkinTextures();
    }

    // манекен стоит на месте и не толкает тебя
    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void pushAwayFrom(Entity entity) {
    }
}

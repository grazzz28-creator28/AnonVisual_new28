package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** DeathSound: свой звук в момент твоей смерти. Слышишь его только ты. */
public final class DeathSound {
    private static final String[] IDS = {"death_tank", "death_wasted"};
    private static boolean was;

    private DeathSound() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean dead = mc.player != null && mc.player.isDead();
            if (dead && !was && Extras.on("deathSound")) play(mc);
            was = dead;
        });
    }

    static void play(MinecraftClient mc) {
        int i = Math.max(0, Math.min(IDS.length - 1, Settings.getInt("deathSound.sound")));
        mc.getSoundManager().play(PositionedSoundInstance.master(
                SoundEvent.of(Identifier.of("anonvisual", IDS[i])), 1f, Settings.get("deathSound.volume")));
    }
}

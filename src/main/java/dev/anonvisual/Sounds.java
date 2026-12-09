package dev.anonvisual;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Sounds: свои звуки при обычных ударах и критах. Слышишь их только ты.
 * Звук играет сразу в момент удара, без ожидания ответа сервера, поэтому задержки нет.
 * Крит определяется по тем же условиям, что и в игре (падение, не на земле, не бег, замах заряжен).
 * Родной звук удара, который присылает сервер, глушится, чтобы не накладывался на свой.
 */
public final class Sounds {
    private static final long WINDOW = 700;

    private static long attackAt;
    private static boolean muteNative;

    private Sounds() {}

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && player == MinecraftClient.getInstance().player && !player.isSpectator()
                    && Extras.on("sounds") && entity instanceof LivingEntity living && living.isAlive()
                    && !(living instanceof ArmorStandEntity)) {
                int index = Settings.getInt(Crit.predict(player, living) ? "sounds.crit" : "sounds.hit");
                attackAt = System.currentTimeMillis();
                muteNative = SoundList.id(index) != null;
                play(index);
            }
            return ActionResult.PASS;
        });
    }

    /**
     * Вызывается для каждого звука от сервера. Возвращает true, если родной звук удара нужно заглушить.
     * Работает только в окне после твоего удара, звуки чужих ударов остаются как есть.
     */
    public static boolean onServerSound(Identifier id) {
        if (!Extras.on("sounds") || !muteNative || System.currentTimeMillis() - attackAt > WINDOW) return false;
        return id.getPath().startsWith("entity.player.attack.");
    }

    /** Проигрывает звук с текущими громкостью и высотой. Используется и для проверки из меню. */
    static void play(int index) {
        String id = SoundList.id(index);
        if (id == null) return;
        float pitch = SoundList.pitch(Settings.get("sounds.pitch"), Settings.on("sounds.vary"),
                ThreadLocalRandom.current().nextFloat());
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(
                SoundEvent.of(Identifier.of("anonvisual", id)), pitch, Settings.get("sounds.volume")));
    }
}

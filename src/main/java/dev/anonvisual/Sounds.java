package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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
 * Что именно был за удар, решает сервер: он присылает один из звуков entity.player.attack.*
 * (crit, strong, weak, knockback, sweep). По нему мы и выбираем звук, поэтому крит всегда
 * играет «критический» звук, а обычный удар играет «обычный». Родной звук удара при этом заглушается.
 */
public final class Sounds {
    private static final long WINDOW = 700;
    private static final long FALLBACK = 450;

    private static long attackAt;
    private static boolean resolved = true;
    private static boolean predictedCrit;

    private Sounds() {}

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && player == MinecraftClient.getInstance().player && !player.isSpectator()
                    && Extras.on("sounds") && entity instanceof LivingEntity living && living.isAlive()
                    && !(living instanceof ArmorStandEntity)) {
                attackAt = System.currentTimeMillis();
                resolved = false;
                predictedCrit = Crit.predict(player, living);
            }
            return ActionResult.PASS;
        });
        // запасной вариант: сервер не прислал звук удара, тогда берём предсказание
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!resolved && System.currentTimeMillis() - attackAt > FALLBACK) {
                resolved = true;
                if (Extras.on("sounds")) play(Settings.getInt(predictedCrit ? "sounds.crit" : "sounds.hit"));
            }
        });
    }

    /**
     * Вызывается для каждого звука от сервера. Возвращает true, если родной звук удара нужно заглушить.
     * Работает только в окне после твоего удара, звуки чужих ударов остаются как есть.
     */
    public static boolean onServerSound(Identifier id) {
        if (!Extras.on("sounds") || attackAt == 0 || System.currentTimeMillis() - attackAt > WINDOW) return false;
        String path = id.getPath();
        if (!path.startsWith("entity.player.attack.")) return false;
        boolean crit = path.endsWith(".crit");
        int index = Settings.getInt(crit ? "sounds.crit" : "sounds.hit");
        if (!resolved && !path.endsWith(".nodamage")) {
            resolved = true;
            play(index);
        }
        // родной звук глушим, только если вместо него есть свой
        return SoundList.id(index) != null;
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

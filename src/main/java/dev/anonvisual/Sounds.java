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
 * Звук играет сразу в момент удара, без ожидания ответа сервера, поэтому задержки нет.
 * Крит определяется по тем же условиям, что и в игре (падение, не на земле, не бег, замах заряжен).
 * Родной звук удара, который присылает сервер, глушится, чтобы не накладывался на свой.
 */
public final class Sounds {
    private static final long WINDOW = 700;

    private static long attackAt;
    private static boolean predictedCrit;
    // ждём звук удара от сервера, чтобы различить крит и обычный удар
    private static boolean pending;

    private Sounds() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            // сервер не прислал звук удара за 220 мс: играем по предсказанию клиента
            if (pending && System.currentTimeMillis() - attackAt > 220) {
                pending = false;
                play(Settings.getInt(predictedCrit ? "sounds.crit" : "sounds.hit"));
            }
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && player == MinecraftClient.getInstance().player && !player.isSpectator()
                    && Extras.on("sounds") && entity instanceof LivingEntity living && living.isAlive()
                    && !(living instanceof ArmorStandEntity)) {
                predictedCrit = Crit.predict(player, living);
                attackAt = System.currentTimeMillis();
                // решает сервер: его звук (крит, сильный, слабый) точнее предсказания
                pending = true;
            }
            return ActionResult.PASS;
        });
    }

    /**
     * Вызывается для каждого звука от сервера. Возвращает true, если родной звук удара нужно заглушить.
     * Работает только в окне после твоего удара, звуки чужих ударов остаются как есть.
     */
    public static boolean onServerSound(Identifier id) {
        if (!Extras.on("sounds") || System.currentTimeMillis() - attackAt > WINDOW) return false;
        String path = id.getPath();
        if (!path.startsWith("entity.player.attack.")) return false;
        boolean decides = path.endsWith(".crit") || path.endsWith(".strong") || path.endsWith(".weak")
                || path.endsWith(".nodamage");
        if (decides && pending) {
            pending = false;
            play(Settings.getInt(path.endsWith(".crit") ? "sounds.crit" : "sounds.hit"));
        }
        return true; // родные звуки удара всегда заглушаем, играет только выбранный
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

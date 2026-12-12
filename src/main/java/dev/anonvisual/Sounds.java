package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.effect.StatusEffects;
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
    private static boolean predictedCrit;
    private static boolean corrected;
    // удар во время бега: клиент не знает, посчитает ли сервер его критом, поэтому ждём ответ сервера
    private static boolean pending;

    private Sounds() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            // сервер не ответил за 150 мс: играем обычный удар
            if (pending && System.currentTimeMillis() - attackAt > 150) {
                pending = false;
                play(Settings.getInt("sounds.hit"));
            }
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && player == MinecraftClient.getInstance().player && !player.isSpectator()
                    && Extras.on("sounds") && entity instanceof LivingEntity living && living.isAlive()
                    && !(living instanceof ArmorStandEntity)) {
                boolean crit = Crit.predict(player, living);
                attackAt = System.currentTimeMillis();
                predictedCrit = crit;
                corrected = false;
                pending = false;
                muteNative = SoundList.id(Settings.getInt("sounds.crit")) != null
                        || SoundList.id(Settings.getInt("sounds.hit")) != null;
                // бег был единственной причиной «не крит»: решает сервер
                boolean sprintOnly = !crit && player.isSprinting() && FxMath.critical(
                        player.getAttackCooldownProgress(0.5f), player.fallDistance, player.isOnGround(),
                        player.isClimbing(), player.isTouchingWater(),
                        player.hasStatusEffect(StatusEffects.BLINDNESS), player.hasVehicle(), false);
                if (sprintOnly) pending = true;
                else play(Settings.getInt(crit ? "sounds.crit" : "sounds.hit"));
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
        boolean serverCrit = path.endsWith(".crit");
        if (pending) {
            // сервер ответил: играем тот звук, который он выбрал
            pending = false;
            play(Settings.getInt(serverCrit ? "sounds.crit" : "sounds.hit"));
        } else if (serverCrit && !predictedCrit && !corrected) {
            // клиент ошибся и принял крит за обычный удар: добавляем звук крита
            corrected = true;
            play(Settings.getInt("sounds.crit"));
        }
        return muteNative;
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

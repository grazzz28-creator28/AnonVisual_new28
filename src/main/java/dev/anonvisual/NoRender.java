package dev.anonvisual;

import net.minecraft.particle.ParticleType;
import net.minecraft.particle.ParticleTypes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NoRender: скрывает то, что мешает смотреть. Решения для миксинов собраны здесь.
 * Слепота, тьма, туман и тыква не убираются: это часть правил игры.
 * Частицы фейерверка не трогаются: игра не умеет работать без них и закрылась бы с ошибкой.
 */
public final class NoRender {
    /** Какая настройка отвечает за каждый вид частиц игры. */
    private static final Map<ParticleType<?>, String> GROUPS = new HashMap<>();

    static {
        group("pExplosion", ParticleTypes.EXPLOSION, ParticleTypes.EXPLOSION_EMITTER);
        group("pSmoke", ParticleTypes.SMOKE, ParticleTypes.LARGE_SMOKE, ParticleTypes.WHITE_SMOKE,
                ParticleTypes.CAMPFIRE_COSY_SMOKE, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE);
        group("pPoof", ParticleTypes.POOF, ParticleTypes.CLOUD);
        group("pPotion", ParticleTypes.ENTITY_EFFECT, ParticleTypes.EFFECT, ParticleTypes.INSTANT_EFFECT,
                ParticleTypes.WITCH);
        group("pFlame", ParticleTypes.FLAME, ParticleTypes.SMALL_FLAME, ParticleTypes.SOUL_FIRE_FLAME,
                ParticleTypes.LAVA);
        group("pWater", ParticleTypes.RAIN, ParticleTypes.SPLASH, ParticleTypes.BUBBLE,
                ParticleTypes.BUBBLE_POP, ParticleTypes.DRIPPING_WATER, ParticleTypes.FALLING_WATER,
                ParticleTypes.DRIPPING_LAVA, ParticleTypes.FALLING_LAVA);
        group("pCrit", ParticleTypes.CRIT, ParticleTypes.ENCHANTED_HIT, ParticleTypes.SWEEP_ATTACK,
                ParticleTypes.DAMAGE_INDICATOR);
        group("pTotem", ParticleTypes.TOTEM_OF_UNDYING);
        group("pBlock", ParticleTypes.BLOCK, ParticleTypes.ITEM);
        group("pMagic", ParticleTypes.PORTAL, ParticleTypes.REVERSE_PORTAL, ParticleTypes.ENCHANT);
        group("pGuardian", ParticleTypes.ELDER_GUARDIAN);
    }

    private NoRender() {}

    private static void group(String setting, ParticleType<?>... types) {
        for (ParticleType<?> type : List.of(types)) GROUPS.put(type, setting);
    }

    /** Включена ли функция и нужный переключатель в ней. */
    public static boolean hides(String setting) {
        return AnonVisual.config != null && Extras.on("noRender") && Settings.on("noRender." + setting);
    }

    public static boolean hidesParticle(ParticleType<?> type) {
        String setting = GROUPS.get(type);
        return setting != null && hides(setting);
    }

    /** 0 обычный огонь, 1 низкий, 2 очень низкий, 3 убрать. */
    public static int fire() {
        return AnonVisual.config != null && Extras.on("noRender") ? Settings.getInt("noRender.fire") : 0;
    }

    /** Насколько опустить щит в виде от первого лица. */
    public static float shieldDrop() {
        return Extras.on("noRender") ? Settings.get("noRender.shield") : 0f;
    }
}

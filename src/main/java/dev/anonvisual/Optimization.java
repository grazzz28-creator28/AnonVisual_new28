package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.text.Text;

import java.util.function.BinaryOperator;
import java.util.function.Function;

/**
 * Меняет настройки графики ради FPS и возвращает прежние при выключении.
 * Настройки только понижаются: то, что у игрока уже ниже, не трогается.
 */
public final class Optimization {
    //                                         Красиво  Баланс  Максимум FPS
    private static final int[] VIEW =            {12,     10,     8};
    private static final int[] SIMULATION =      {8,      6,      5};
    private static final double[] ENTITIES =     {1.0,    0.75,   0.75};
    private static final int[] BIOME_BLEND =     {3,      2,      1};
    private static final boolean[] SHADOWS =     {true,   false,  false};

    private Optimization() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            // ждём закрытия меню, чтобы мир не перезагружался на каждый клик
            if (mc.currentScreen instanceof MenuScreen) return;
            Config c = AnonVisual.config;
            String wanted = c.optimization ? signature(c) : "";
            if (wanted.equals(c.optimizationState)) return;

            restore(mc.options);
            if (c.optimization) apply(mc.options);
            c.optimizationState = wanted;
            mc.options.write();
            c.save();
            if (mc.player != null) {
                mc.player.sendMessage(Text.literal(c.optimization
                        ? "AnonVisual: оптимизация включена"
                        : "AnonVisual: прежние настройки возвращены"), true);
            }
        });
    }

    private static String signature(Config c) {
        return Settings.getInt("optimization.preset") + "|" + Settings.on("optimization.keepClouds")
                + "|" + Settings.on("optimization.keepParticles") + "|" + c.clouds;
    }

    private static void apply(GameOptions o) {
        int p = Settings.getInt("optimization.preset");
        change("view", o.getViewDistance(), VIEW[p], Math::min);
        change("simulation", o.getSimulationDistance(), SIMULATION[p], Math::min);
        change("entities", o.getEntityDistanceScaling(), ENTITIES[p], Math::min);
        change("biomeBlend", o.getBiomeBlendRadius(), BIOME_BLEND[p], Math::min);
        change("shadows", o.getEntityShadows(), SHADOWS[p], (a, b) -> a && b);
        change("graphics", o.getGraphicsMode(), p == 2 ? GraphicsMode.FAST : GraphicsMode.FANCY,
                Optimization::lower);

        if (!Settings.on("optimization.keepClouds")) {
            // если включён свой цвет облаков, полностью их не убираем
            CloudRenderMode clouds = p == 2 && !AnonVisual.config.clouds
                    ? CloudRenderMode.OFF : CloudRenderMode.FAST;
            change("clouds", o.getCloudRenderMode(), clouds, Optimization::lower);
        }
        if (!Settings.on("optimization.keepParticles") && p > 0) {
            // "минимум" не используем: пропали бы красивые эффекты
            change("particles", o.getParticles(), ParticlesMode.DECREASED,
                    (a, b) -> a.ordinal() >= b.ordinal() ? a : b);
        }
    }

    private static <E extends Enum<E>> E lower(E a, E b) {
        return a.ordinal() <= b.ordinal() ? a : b;
    }

    private static <T> void change(String id, SimpleOption<T> option, T target, BinaryOperator<T> pick) {
        T old = option.getValue();
        T next = pick.apply(old, target);
        if (next.equals(old)) return;
        option.setValue(next);
        AnonVisual.config.optimizationBackup.put(id,
                new String[]{String.valueOf(old), String.valueOf(option.getValue())});
    }

    private static void restore(GameOptions o) {
        back("view", o.getViewDistance(), Integer::valueOf);
        back("simulation", o.getSimulationDistance(), Integer::valueOf);
        back("entities", o.getEntityDistanceScaling(), Double::valueOf);
        back("biomeBlend", o.getBiomeBlendRadius(), Integer::valueOf);
        back("shadows", o.getEntityShadows(), Boolean::valueOf);
        back("graphics", o.getGraphicsMode(), GraphicsMode::valueOf);
        back("clouds", o.getCloudRenderMode(), CloudRenderMode::valueOf);
        back("particles", o.getParticles(), ParticlesMode::valueOf);
        AnonVisual.config.optimizationBackup.clear();
    }

    private static <T> void back(String id, SimpleOption<T> option, Function<String, T> parse) {
        String[] saved = AnonVisual.config.optimizationBackup.get(id);
        if (saved == null || saved.length != 2) return;
        // если игрок потом сам изменил настройку, его выбор не перезаписываем
        if (!String.valueOf(option.getValue()).equals(saved[1])) return;
        try {
            option.setValue(parse.apply(saved[0]));
        } catch (IllegalArgumentException e) {
            System.err.println("[AnonVisual] не удалось вернуть настройку " + id);
        }
    }
}

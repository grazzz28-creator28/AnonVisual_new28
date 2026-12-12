package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Cosmetics: плащи, ножи, машины и эмоции. Всё только для вида на экране игрока, на игру не влияет.
 * Плащ и машина рисуются слоем на модели игрока, нож заменяет меч в руке, эмоции двигают части тела.
 */
public final class Cosmetics {
    public static final String[] CAPE_IDS = {"violet", "flame", "ice", "rainbow", "void", "royal"};
    public static final String[] CAPE_NAMES = {"Violet Cape", "Flame Cape", "Ice Cape", "Rainbow Cape", "Void Cape", "Royal Cape"};
    public static final String[] CAPE_INFO = {"Фиолетовый плащ со звездой", "Огненный плащ с языками пламени",
            "Ледяной плащ с кристаллами", "Радужный плащ", "Тёмный плащ со звёздами", "Королевский алый плащ"};

    public static final String[] KNIFE_IDS = {"tactic", "gold", "neon", "frost", "crimson", "dagger"};
    public static final String[] KNIFE_NAMES = {"Tactical Knife", "Golden Knife", "Neon Knife", "Frost Knife", "Crimson Knife", "Dagger"};
    public static final String[] KNIFE_INFO = {"Стальной тактический нож", "Золотой нож", "Неоновый нож",
            "Ледяной нож", "Багровый нож", "Длинный кинжал с золотой гардой"};

    public static final String[] CAR_IDS = {"sedan", "sport", "jeep", "retro"};
    public static final String[] CAR_NAMES = {"Sedan", "Sports Car", "Jeep", "Retro Car"};
    public static final String[] CAR_INFO = {"Синий кабриолет вокруг игрока", "Красный спорткар со спойлером",
            "Зелёный джип с дугой", "Жёлтая ретро-машина"};

    public static final String[] EMOTE_NAMES = {"Wave", "Dance", "Cheer", "Bow", "Clap", "Salute"};
    public static final String[] EMOTE_INFO = {"Помахать рукой", "Танец", "Поднять руки вверх", "Поклон",
            "Аплодисменты", "Отдать честь"};

    /** Что выбрано для состояния отрисовки игрока: {плащ, машина}. */
    private static final Map<PlayerEntityRenderState, int[]> CHOSEN = new WeakHashMap<>();

    private Cosmetics() {}

    /** Выбранный пункт категории: capes, knives или cars; -1, если ничего. */
    public static int sel(String category) {
        Float v = AnonVisual.config.values.get("cos." + category);
        return v == null ? -1 : Math.round(v);
    }

    /** Выбор пункта; повторное нажатие на выбранный снимает выбор. */
    public static void pick(String category, int index) {
        if (sel(category) == index) AnonVisual.config.values.remove("cos." + category);
        else AnonVisual.config.values.put("cos." + category, (float) index);
        AnonVisual.config.save();
    }

    private static boolean allowed(Object player, String category) {
        return player == MinecraftClient.getInstance().player || Settings.getInt(category + ".who") == 1;
    }

    /** Нож для руки: индекс 100 и больше, чтобы отличать от мечей. */
    public static int knifeIndex(Object player) {
        int k = sel("knives");
        if (k < 0 || k >= KNIFE_IDS.length || !allowed(player, "knives")) return -1;
        return 100 + k;
    }

    /** Вызывается после заполнения состояния игрока. */
    public static void mark(AbstractClientPlayerEntity player, PlayerEntityRenderState state) {
        int cape = sel("capes");
        int car = sel("cars");
        boolean elytra = player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
        if (cape >= CAPE_IDS.length || !allowed(player, "capes") || elytra || player.isInvisible()) cape = -1;
        if (car >= CAR_IDS.length || !allowed(player, "cars") || player.isInvisible()) car = -1;
        if (cape >= 0 || car >= 0) {
            synchronized (CHOSEN) {
                CHOSEN.put(state, new int[]{cape, car});
            }
        }
        if (player == MinecraftClient.getInstance().player) Emotes.mark(state);
    }

    public static void render(PlayerEntityRenderState state, MatrixStack matrices, VertexConsumerProvider vcp, int light,
                              float swing, float amp) {
        int[] chosen;
        synchronized (CHOSEN) {
            chosen = CHOSEN.get(state);
        }
        if (chosen == null) return;
        if (chosen[0] >= 0) cape(state, matrices, vcp, light, swing, amp, "cape_" + CAPE_IDS[chosen[0]]);
        if (chosen[1] >= 0) car(state, matrices, vcp, light, swing, "car_" + CAR_IDS[chosen[1]]);
    }

    private static void cape(PlayerEntityRenderState state, MatrixStack matrices, VertexConsumerProvider vcp, int light,
                             float swing, float amp, String id) {
        CustomModels.Built b = CustomModels.build(id);
        ModelPart part = b.root() == null ? null : b.parts().get("cape");
        if (part == null) return;
        float sw = Settings.get("capes.swing");
        float a = Math.min(1f, amp);
        boolean sneak = state.sneaking;
        part.setPivot(0f, sneak ? 2.5f : 0f, sneak ? 2.4f : 2f);
        part.pitch = 0.1f + a * 0.5f * sw + Math.abs((float) Math.sin(swing * 0.6662f)) * a * 0.12f * sw
                + (sneak ? 0.45f : 0f) + (float) Math.sin(state.age * 0.08f) * 0.03f;
        part.yaw = 0f;
        part.roll = (float) Math.sin(swing * 0.6662f) * a * 0.06f * sw;
        Identifier tex = Identifier.of("anonvisual", "textures/entity/model3d/" + id + ".png");
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(tex));
        b.root().render(matrices, vc, light, OverlayTexture.DEFAULT_UV);
    }

    private static void car(PlayerEntityRenderState state, MatrixStack matrices, VertexConsumerProvider vcp, int light,
                            float swing, String id) {
        CustomModels.Built b = CustomModels.build(id);
        if (b.root() == null) return;
        float spin = Settings.on("cars.spin") ? swing * 1.4f : 0f;
        for (String w : new String[]{"whFL", "whFR", "whRL", "whRR"}) {
            ModelPart part = b.parts().get(w);
            if (part != null) part.pitch = spin;
        }
        Identifier tex = Identifier.of("anonvisual", "textures/entity/model3d/" + id + ".png");
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityTranslucent(tex));
        b.root().render(matrices, vc, light, OverlayTexture.DEFAULT_UV);
    }
}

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

    public static final String[] KNIFE_IDS = {"butterfly", "karambit", "bayonet", "flip", "tanto", "bowie", "butterfly_red", "karambit_blue", "karambit_steel", "spiked", "balisong", "butterfly_fade", "butterfly_sapphire", "butterfly_tiger", "butterfly_gamma", "karambit_fade", "karambit_ruby", "karambit_tiger", "karambit_case", "karambit_gamma", "tanto_fade", "tanto_sapphire", "tanto_crimson", "tanto_damascus", "bayonet_fade", "bayonet_case", "bayonet_tiger", "flip_fade", "flip_gamma", "bowie_damascus", "bowie_slaughter", "balisong_fade", "balisong_gold"};
    public static final String[] KNIFE_NAMES = {"Butterfly", "Karambit", "Bayonet", "Flip Knife", "Tanto", "Bowie", "Red Web Butterfly", "Sapphire Karambit", "Marble Karambit", "Spiked Dagger", "Black Balisong", "Butterfly Fade", "Butterfly Sapphire", "Butterfly Tiger Tooth", "Butterfly Gamma", "Karambit Fade", "Karambit Ruby", "Karambit Tiger Tooth", "Karambit Case Hardened", "Karambit Gamma", "Tanto Fade", "Tanto Sapphire", "Tanto Crimson Web", "Tanto Damascus", "M9 Bayonet Fade", "M9 Bayonet Case Hardened", "M9 Bayonet Tiger Tooth", "Flip Fade", "Flip Gamma", "Bowie Damascus", "Bowie Slaughter", "Balisong Fade", "Balisong Gold"};
    public static final String[] KNIFE_INFO = {"Нож-бабочка с фиолетовой рукоятью", "Изогнутый керамбит с кольцом",
            "Штык-нож с долом", "Складной нож с золотым клинком", "Танто со скошенным остриём",
            "Широкий боуи с латунной гардой", "Красный клинок с паутиной, чёрные рукояти", "Синий мраморный керамбит", "Стальной мраморный керамбит", "Кинжал с шипастым кастетом, красные вставки", "Чёрная бабочка: рукояти крутятся при осмотре (G)", "Бабочка: градиент золото-розовый-фиолетовый-синий", "Бабочка: сапфировый доплер", "Бабочка: золотые «тигриные» полосы", "Бабочка: изумрудный градиент", "Керамбит: градиент золото-розовый-синий", "Керамбит: рубиновый доплер", "Керамбит: золотые полосы", "Керамбит: синий с золотом", "Керамбит: изумрудный", "Танто: градиент", "Танто: сапфировый доплер", "Танто: красная паутина", "Танто: дамасская сталь", "Штык-нож: градиент", "Штык-нож: синий с золотом", "Штык-нож: золотые полосы", "Складной нож: градиент", "Складной нож: изумрудный", "Боуи: дамасская сталь, красное дерево", "Боуи: оранжево-красные разводы", "Балисонг: градиент", "Балисонг: золотой клинок, чёрные рукояти"};

    public static final String[] CAR_IDS = {"gclass", "mercedes", "bmw", "audi", "lambo", "bugatti", "porsche", "ferrari", "tesla", "rolls"};
    public static final String[] CAR_NAMES = {"Mercedes G-Class", "Mercedes AMG", "BMW M4", "Audi RS", "Lamborghini",
            "Bugatti", "Porsche 911", "Ferrari", "Tesla", "Rolls-Royce"};
    public static final String[] CAR_INFO = {"Гелик: коробка, запаска, багажник на крыше", "Серебристый седан AMG",
            "Синее купе с «ноздрями»", "Красная Audi с крупной решёткой", "Жёлтый низкий клин", "Синий гиперкар с подковой",
            "Оранжевый 911", "Красная Ferrari", "Белая Tesla без решётки", "Чёрный Rolls-Royce с высокой решёткой"};

    public static final String[] WING_IDS = {"angel", "dark", "phoenix", "ice", "demon", "dragon", "butterfly", "monarch"};
    public static final String[] WING_NAMES = {"Angel Wings", "Shadow Wings", "Phoenix Wings", "Frost Wings", "Demon Wings", "Dragon Wings", "Blue Butterfly", "Monarch"};
    public static final String[] WING_INFO = {"Белые перья с золотой кромкой", "Тёмные перья с фиолетовым свечением", "Огненные перья", "Ледяные кристаллы", "Рваные перепончатые крылья с шипами", "Синие крылья дракона", "Голубые крылья-бабочка", "Оранжевые крылья монарха"};
    public static final String[] HAT_IDS = {"wizard", "crown", "halo", "horns", "cat", "bunny", "fox", "visor"};
    public static final String[] HAT_NAMES = {"Wizard Hat", "Crown", "Halo", "Devil Horns", "Cat Ears", "Bunny Ears", "Fox Mask", "Cyber Visor"};
    public static final String[] HAT_INFO = {"Синий колпак мага со звёздами", "Золотая корона с камнями", "Сияющий нимб над головой", "Красно-чёрные рога", "Ободок с кошачьими ушками", "Длинные ушки кролика", "Белая маска лисы с красными узорами", "Футуристический визор"};
    public static final String[] PET_IDS = {"dragon", "owl", "fox", "cat", "panda", "pig"};
    public static final String[] PET_NAMES = {"Dragonling", "Owl", "Fox", "Black Cat", "Panda", "Piglet"};
    public static final String[] PET_INFO = {"Маленький фиолетовый дракончик", "Сова с большими глазами", "Рыжая лиса", "Чёрный кот с зелёными глазами", "Круглая панда", "Розовый поросёнок"};
    public static final String[] MSWORD_IDS = {"ember", "saber", "frostaxe", "scythe", "glaive", "mace", "morning", "trident"};
    public static final String[] MSWORD_NAMES = {"Ember Cleaver", "Moonlit Saber", "Frost Axe", "Void Scythe", "Emerald Glaive", "Royal Mace", "Spiked Mace", "Thunder Trident"};
    public static final String[] MSWORD_INFO = {"Широкий клинок с языками пламени", "Изогнутая серебристая сабля", "Ледяной двусторонний топор", "Коса с фиолетовым лезвием", "Зелёная глефа", "Золотая булава с рубинами", "Стальная булава с шипами", "Трезубец с золотой гардой"};

    public static final String[] EMOTE_NAMES = {"Wave", "Dance", "Cheer", "Bow", "Clap", "Salute", "Flex", "Spin", "Shrug", "Facepalm"};
    public static final String[] EMOTE_INFO = {"Помахать рукой", "Танец", "Поднять руки вверх", "Поклон",
            "Аплодисменты", "Отдать честь", "Показать мышцы", "Крутиться вокруг себя", "Пожать плечами", "Рука-лицо"};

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
        return player instanceof net.minecraft.entity.Entity e && Friends.shows(e, Settings.getInt(category + ".who"));
    }

    /** Нож для руки: индекс 100 и больше, чтобы отличать от мечей. */
    public static int knifeIndex(Object player) {
        int k = sel("knives");
        if (k < 0 || k >= KNIFE_IDS.length || !allowed(player, "knives")) return -1;
        return 100 + k;
    }

    /** Мечи и булавы из Cosmetics: индекс 200 и больше. */
    public static int swordIndex(Object player) {
        int k = sel("mswords");
        if (k < 0 || k >= MSWORD_IDS.length || !allowed(player, "mswords")) return -1;
        return 200 + k;
    }

    /** Вызывается после заполнения состояния игрока. */
    public static void mark(AbstractClientPlayerEntity player, PlayerEntityRenderState state) {
        int cape = sel("capes");
        int car = sel("cars");
        boolean elytra = player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
        if (cape >= CAPE_IDS.length || !allowed(player, "capes") || elytra || player.isInvisible()) cape = -1;
        if (car >= CAR_IDS.length || !allowed(player, "cars") || player.isInvisible()) car = -1;
        int wing = sel("wings"), hat = sel("hats"), pet = sel("pets");
        if (wing >= WING_IDS.length || !allowed(player, "wings") || elytra || player.isInvisible()) wing = -1;
        if (hat >= HAT_IDS.length || !allowed(player, "hats") || player.isInvisible()) hat = -1;
        if (pet >= PET_IDS.length || !allowed(player, "pets") || player.isInvisible()) pet = -1;
        if (car >= 0) {
            wing = -1;
            hat = -1;
            pet = -1;
        }
        if (cape >= 0 || car >= 0 || wing >= 0 || hat >= 0 || pet >= 0) {
            synchronized (CHOSEN) {
                CHOSEN.put(state, new int[]{cape, car, wing, hat, pet});
            }
        }
        if (car >= 0) {
            // от 3-го лица виден только автомобиль: тело игрока прячем (от 1-го лица рисуются обычные руки)
            state.invisible = true;
            state.invisibleToPlayer = true;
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
        if (chosen.length > 2) {
            if (chosen[2] >= 0) wings(state, matrices, vcp, light, amp, "wing_" + WING_IDS[chosen[2]]);
            if (chosen[3] >= 0) hat(state, matrices, vcp, light, "hat_" + HAT_IDS[chosen[3]]);
            if (chosen[4] >= 0) pet(state, matrices, vcp, light, "pet_" + PET_IDS[chosen[4]]);
        }
    }

    private static void wings(PlayerEntityRenderState state, MatrixStack matrices, VertexConsumerProvider vcp, int light,
                              float amp, String id) {
        float size = Settings.get("wings.size");
        float flap = Settings.get("wings.flap");
        float t = state.age * 0.18f;
        float f = (0.18f + 0.28f * (float) Math.sin(t)) * flap * (1f + Math.min(1f, amp) * 0.5f);
        boolean sneak = state.sneaking;
        matrices.push();
        if (sneak) {
            matrices.translate(0f, 2.5f / 16f, 2.4f / 16f);
            matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotation(0.5f));
        }
        matrices.translate(0f, -2.5f / 16f, 2.6f / 16f);
        matrices.scale(size, size, size);
        matrices.translate(0f, 2.5f / 16f, -2.6f / 16f);
        MeshModels.render(id, matrices, vcp, light, -f, f);
        matrices.pop();
    }

    private static void hat(PlayerEntityRenderState state, MatrixStack matrices, VertexConsumerProvider vcp, int light, String id) {
        float size = Settings.get("hats.size");
        matrices.push();
        if (state.sneaking) matrices.translate(0f, 4.2f / 16f, 0f);
        matrices.multiply(new org.joml.Quaternionf().rotationZYX(0f, (float) Math.toRadians(state.relativeHeadYaw),
                (float) Math.toRadians(state.pitch)));
        matrices.translate(0f, -8f / 16f, 0f);
        matrices.scale(size, size, size);
        matrices.translate(0f, 8f / 16f, 0f);
        MeshModels.render(id, matrices, vcp, light, 0f, 0f);
        matrices.pop();
    }

    private static void pet(PlayerEntityRenderState state, MatrixStack matrices, VertexConsumerProvider vcp, int light, String id) {
        float size = Settings.get("pets.size");
        float side = Settings.getInt("pets.side") == 0 ? 1f : -1f;
        float t = state.age * 0.1f;
        float bob = (float) Math.sin(t) * 1.4f;
        float f = 0.25f + 0.45f * (float) Math.sin(state.age * 0.45f);
        matrices.push();
        matrices.translate(side * 14f / 16f, (-1f + bob) / 16f, 1f / 16f);
        matrices.scale(size, size, size);
        matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotation((float) Math.sin(t * 0.7) * 0.25f));
        MeshModels.render(id, matrices, vcp, light, -f, f);
        matrices.pop();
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
        float spin = Settings.on("cars.spin") ? swing * 1.4f : 0f;
        if (MeshModels.has(id)) {
            float sz = Settings.get("cars.size");
            matrices.push();
            matrices.translate(0f, 24f / 16f, 0f);
            matrices.scale(sz, sz, sz);
            matrices.translate(0f, -24f / 16f, 0f);
            MeshModels.render(id, matrices, vcp, light, 0f, 0f, spin);
            matrices.pop();
            return;
        }
        CustomModels.Built b = CustomModels.build(id);
        if (b.root() == null) return;
        for (String w : new String[]{"whFL", "whFR", "whRL", "whRR"}) {
            ModelPart part = b.parts().get(w);
            if (part != null) part.pitch = spin;
        }
        Identifier tex = Identifier.of("anonvisual", "textures/entity/model3d/" + id + ".png");
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityTranslucent(tex));
        float size = Settings.get("cars.size");
        matrices.push();
        // увеличиваем от земли (в модели земля на высоте 24 пикселя)
        matrices.translate(0f, 24f / 16f, 0f);
        matrices.scale(size, size, size);
        matrices.translate(0f, -24f / 16f, 0f);
        b.root().render(matrices, vc, light, OverlayTexture.DEFAULT_UV);
        matrices.pop();
    }
}

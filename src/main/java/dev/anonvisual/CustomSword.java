package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Quaternionf;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * CustomSword: любой меч в руке рисуется как 3D-модель (кристальный, огненный, катана, королевский, ледяной).
 * Меняется только вид: урон, скорость и всё остальное у меча прежнее.
 */
public final class CustomSword {
    private static final Map<PlayerEntityRenderState, Integer> CHOSEN = new WeakHashMap<>();

    private static boolean FIRST;

    public static boolean first() {
        return FIRST;
    }

    private CustomSword() {}

    public static boolean isSword(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.isIn(ItemTags.SWORDS);
    }

    private static int pick(Object player) {
        int knife = Cosmetics.knifeIndex(player);
        if (knife >= 0) return knife; // нож из Cosmetics важнее меча из CustomSword
        int cs = Cosmetics.swordIndex(player);
        if (cs >= 0) return cs;
        if (!Extras.on("customSword")) return -1;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!(player instanceof net.minecraft.entity.Entity e) || !Friends.shows(e, Settings.getInt("customSword.who"))) return -1;
        int index = Settings.getInt("customSword.model");
        return ModelList.swordId(index) == null ? -1 : index;
    }

    /** Третье лицо: запоминает выбор и убирает обычный меч из руки. */
    public static void mark(AbstractClientPlayerEntity player, PlayerEntityRenderState state) {
        int index = pick(player);
        if (index < 0 || !isSword(player.getMainHandStack())) return;
        synchronized (CHOSEN) {
            CHOSEN.put(state, index);
        }
        if (state.mainArm == Arm.RIGHT) state.rightHandItemState.clear();
        else state.leftHandItemState.clear();
    }

    public static Integer chosen(PlayerEntityRenderState state) {
        synchronized (CHOSEN) {
            return CHOSEN.get(state);
        }
    }

    /** Первое лицо: true, если меч нарисован нами и обычную модель рисовать не надо. */
    public static boolean drawFirstPerson(Object entity, ItemStack stack, boolean left, MatrixStack matrices,
                                          VertexConsumerProvider vcp, int light) {
        if (entity != MinecraftClient.getInstance().player || !isSword(stack)) return false;
        int index = pick(entity);
        if (index < 0) return false;
        matrices.push();
        display(matrices, true, left);
        FIRST = true;
        boolean ok;
        try {
            ok = draw(index, matrices, vcp, light);
        } finally {
            FIRST = false;
        }
        matrices.pop();
        return ok;
    }

    /** Те же сдвиги, что у обычных предметов «в руке» в игре, чтобы меч лежал в ладони как настоящий. */
    public static void display(MatrixStack m, boolean first, boolean left) {
        float side = left ? -1f : 1f;
        float tx = first ? 1.13f : 0f, ty = first ? 3.2f : 4f, tz = first ? 1.13f : 0.5f;
        float ry = first ? (left ? 90f : -90f) : -90f;
        float rz = first ? (left ? -25f : 25f) : 55f;
        float s = first ? 0.68f : 0.85f;
        m.translate(side * tx / 16f, ty / 16f, tz / 16f);
        m.multiply(new Quaternionf().rotationXYZ(0f, (float) Math.toRadians(first ? ry : side * ry), (float) Math.toRadians(first ? rz : side * rz)));
        m.scale(s, s, s);
    }

    public static boolean draw(int index, MatrixStack m, VertexConsumerProvider vcp, int light) {
        String id = ModelList.swordId(index);
        if (id == null) return false;
        float size = id.startsWith("knife_") ? Settings.get("knives.size")
                : id.startsWith("msword_") ? Settings.get("mswords.size") : Settings.get("customSword.size");
        if (id.equals(ModelList.PAINT_ID)) {
            // меч, нарисованный игроком: рисунок вытянут в объём, как плоские предметы в игре
            m.push();
            m.scale(size, size, size);
            boolean ok = SwordPaint.draw(m, vcp, light);
            m.pop();
            return ok;
        }
        if (id.startsWith("msword_") && MeshModels.has(id)) {
            m.push();
            m.scale(size, size, size);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45f));
            m.scale(-1f, -1f, 1f);
            boolean ok = MeshModels.render(id, m, vcp, light, 0f, 0f);
            m.pop();
            return ok;
        }
        if (id.startsWith("knife_") && MeshModels.has(id)) {
            m.push();
            if (FIRST) KnifeInspect.offset(m);
            m.scale(size, size, size);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45f));
            m.scale(-1f, -1f, 1f);
            float[] rl = KnifeInspect.rolls();
            if (FIRST) KnifeInspect.pose(m, id);
            boolean ok = MeshModels.render(id, m, vcp, light, rl[0], rl[1]);
            m.pop();
            return ok;
        }
        CustomModels.Built b = CustomModels.build(id);
        if (b.root() == null) return false;
        Identifier tex = Identifier.of("anonvisual", "textures/entity/model3d/" + id + ".png");
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityTranslucent(tex));
        m.push();
        if (FIRST && id.startsWith("knife_")) KnifeInspect.offset(m);
        m.scale(size, size, size);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45f));
        m.scale(-1f, -1f, 1f);
        if (id.startsWith("knife_")) KnifeInspect.parts(id, b.parts());
        if (FIRST && id.startsWith("knife_")) KnifeInspect.pose(m, id);
        b.root().render(m, vc, light, OverlayTexture.DEFAULT_UV);
        m.pop();
        return true;
    }
}

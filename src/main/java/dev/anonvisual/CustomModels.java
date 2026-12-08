package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

import java.io.BufferedReader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * CustomModels: настоящие 3D-модели персонажей (робот, рыцарь, лис, дракон, кот, волшебник).
 * Тело игрока заменяется моделью со своей геометрией и текстурой. Размер совпадает с игроком
 * (высота 32 пикселя модели), хитбокс не трогаем вообще: меняется только рисунок.
 */
public final class CustomModels {
    /** Какой персонаж выбран для состояния отрисовки игрока (состояние живёт один кадр). */
    private static final Map<PlayerEntityRenderState, Integer> CHOSEN = new WeakHashMap<>();
    private static final Map<String, Built> CACHE = new HashMap<>();
    private static final Built NONE = new Built(null, null, null);

    private CustomModels() {}

    record Built(ModelPart root, Map<String, ModelPart> parts, ModelSpec spec) {}

    /** Вызывается после заполнения состояния игрока: прячет обычное тело, если нужна модель. */
    public static void mark(AbstractClientPlayerEntity player, PlayerEntityRenderState state) {
        if (!Extras.on("customModels")) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (player != mc.player && Settings.getInt("customModels.who") != 1) return;
        int index = Settings.getInt("customModels.model");
        if (ModelList.id(index) == null) return;
        synchronized (CHOSEN) {
            CHOSEN.put(state, index);
        }
        state.invisible = true;
        state.invisibleToPlayer = true;
    }

    public static Integer chosen(PlayerEntityRenderState state) {
        synchronized (CHOSEN) {
            return CHOSEN.get(state);
        }
    }

    public static void render(PlayerEntityRenderState state, MatrixStack matrices, VertexConsumerProvider vcp, int light,
                              float swing, float amp) {
        Integer index = chosen(state);
        if (index == null) return;
        String id = ModelList.id(index);
        if (id == null) return;
        Built b = build(id);
        if (b == NONE) return;

        boolean sneak = state.sneaking;
        float attack = state.handSwingProgress;
        for (Map.Entry<String, ModelPart> e : b.parts.entrySet()) {
            ModelSpec.PartDef def = def(b.spec, e.getKey());
            float[] a = ModelAnim.pose(e.getKey(), swing, amp, state.age, state.yawDegrees, state.pitch, sneak, attack);
            ModelPart p = e.getValue();
            p.setPivot(def.pivot[0], def.pivot[1] + a[3], def.pivot[2] + a[4]);
            p.pitch = def.rot[0] + a[0];
            p.yaw = def.rot[1] + a[1];
            p.roll = def.rot[2] + a[2];
        }
        Identifier tex = Identifier.of("anonvisual", "textures/entity/model3d/" + id + ".png");
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityTranslucent(tex));
        b.root.render(matrices, vc, light, OverlayTexture.getUv(0.0F, state.hurt));
    }

    private static ModelSpec.PartDef def(ModelSpec spec, String name) {
        for (ModelSpec.PartDef p : spec.parts) if (p.name.equals(name)) return p;
        return spec.parts.get(0);
    }

    static Built build(String id) {
        Built cached = CACHE.get(id);
        if (cached != null) return cached;
        Built built = NONE;
        try {
            Optional<Resource> res = MinecraftClient.getInstance().getResourceManager()
                    .getResource(Identifier.of("anonvisual", "models3d/" + id + ".txt"));
            if (res.isPresent()) {
                try (BufferedReader in = res.get().getReader()) {
                    built = make(ModelSpec.parse(in));
                }
            }
        } catch (Exception | LinkageError e) {
            built = NONE;
        }
        CACHE.put(id, built);
        return built;
    }

    private static Built make(ModelSpec spec) {
        ModelData data = new ModelData();
        Map<String, ModelPartData> nodes = new HashMap<>();
        Map<String, String> path = new HashMap<>();
        for (ModelSpec.PartDef p : spec.parts) {
            ModelPartBuilder pb = ModelPartBuilder.create();
            for (ModelSpec.BoxDef bx : spec.boxes) {
                if (!bx.part.equals(p.name)) continue;
                pb.uv(bx.u, bx.v);
                if (bx.inflate != 0f) {
                    pb.cuboid(bx.x, bx.y, bx.z, bx.w, bx.h, bx.d, new net.minecraft.client.model.Dilation(bx.inflate));
                } else {
                    pb.cuboid(bx.x, bx.y, bx.z, bx.w, bx.h, bx.d);
                }
            }
            ModelPartData parent = p.parent == null ? data.getRoot() : nodes.get(p.parent);
            nodes.put(p.name, parent.addChild(p.name, pb,
                    ModelTransform.of(p.pivot[0], p.pivot[1], p.pivot[2], p.rot[0], p.rot[1], p.rot[2])));
            path.put(p.name, p.parent == null ? p.name : path.get(p.parent) + "/" + p.name);
        }
        ModelPart root = TexturedModelData.of(data, spec.texW, spec.texH).createModel();
        Map<String, ModelPart> parts = new HashMap<>();
        for (ModelSpec.PartDef p : spec.parts) {
            ModelPart cur = root;
            for (String step : path.get(p.name).split("/")) cur = cur.getChild(step);
            parts.put(p.name, cur);
        }
        return new Built(root, parts, spec);
    }
}

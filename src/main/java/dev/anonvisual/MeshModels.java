package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Гладкие (не блочные) модели: сетка из вершин с нормалями и текстурными координатами.
 * Формат models3d/&lt;id&gt;.mesh: «part имя px py pz», «v x y z u v nx ny nz», «q a b c d». Координаты в пикселях (1/16 блока).
 */
public final class MeshModels {
    private record MPart(String name, float px, float py, float pz, float[] v, int[] q) {}

    private static final Map<String, Identifier> TEX = new HashMap<>();
    private static final Map<String, List<MPart>> CACHE = new HashMap<>();
    private static final List<MPart> NONE = new ArrayList<>();

    private MeshModels() {}

    private static List<MPart> load(String id) {
        List<MPart> hit = CACHE.get(id);
        if (hit != null) return hit;
        List<MPart> out = NONE;
        try {
            Optional<Resource> r = MinecraftClient.getInstance().getResourceManager()
                    .getResource(Identifier.of("anonvisual", "models3d/" + id + ".mesh"));
            if (r.isPresent()) {
                out = new ArrayList<>();
                try (BufferedReader br = r.get().getReader()) {
                    String line;
                    String name = null;
                    float px = 0, py = 0, pz = 0;
                    List<Float> v = new ArrayList<>();
                    List<Integer> q = new ArrayList<>();
                    while ((line = br.readLine()) != null) {
                        String[] t = line.trim().split("\\s+");
                        if (t.length == 0 || t[0].isEmpty()) continue;
                        if (t[0].equals("part")) {
                            if (name != null) out.add(make(name, px, py, pz, v, q));
                            name = t[1];
                            px = Float.parseFloat(t[2]);
                            py = Float.parseFloat(t[3]);
                            pz = Float.parseFloat(t[4]);
                            v = new ArrayList<>();
                            q = new ArrayList<>();
                        } else if (t[0].equals("v")) {
                            for (int i = 1; i <= 8; i++) v.add(Float.parseFloat(t[i]));
                        } else if (t[0].equals("q")) {
                            for (int i = 1; i <= 4; i++) q.add(Integer.parseInt(t[i]));
                        }
                    }
                    if (name != null) out.add(make(name, px, py, pz, v, q));
                }
            }
        } catch (Exception e) {
            out = NONE;
        }
        CACHE.put(id, out);
        return out;
    }

    private static MPart make(String n, float px, float py, float pz, List<Float> v, List<Integer> q) {
        float[] a = new float[v.size()];
        for (int i = 0; i < a.length; i++) a[i] = v.get(i);
        int[] b = new int[q.size()];
        for (int i = 0; i < b.length; i++) b[i] = q.get(i);
        return new MPart(n, px, py, pz, a, b);
    }

    public static boolean has(String id) {
        return load(id) != NONE;
    }

    /** Рисует модель. rollA/rollB — повороты рукоятей-«бабочки» (части hA и hB) вокруг оси Z. */
    public static boolean render(String id, MatrixStack m, VertexConsumerProvider vcp, int light, float rollA, float rollB) {
        return render(id, m, vcp, light, rollA, rollB, 0f);
    }

    /** spin — вращение колёс (части whFL, whFR, whRL, whRR) вокруг оси X. */
    public static boolean render(String id, MatrixStack m, VertexConsumerProvider vcp, int light, float rollA, float rollB, float spin) {
        List<MPart> parts = load(id);
        if (parts == NONE) return false;
        Identifier tex = TEX.computeIfAbsent(id, i -> Identifier.of("anonvisual", "textures/entity/model3d/" + i + "_mesh.png"));
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityTranslucent(tex));
        final float k = 1f / 16f;
        for (MPart p : parts) {
            m.push();
            float roll = p.name.equals("hA") ? rollA : p.name.equals("hB") ? rollB : 0f;
            if (roll != 0f) {
                m.translate(p.px * k, p.py * k, p.pz * k);
                m.multiply(RotationAxis.POSITIVE_Z.rotation(roll));
                m.translate(-p.px * k, -p.py * k, -p.pz * k);
            }
            if (spin != 0f && p.name.startsWith("wh")) {
                m.translate(p.px * k, p.py * k, p.pz * k);
                m.multiply(RotationAxis.POSITIVE_X.rotation(spin));
                m.translate(-p.px * k, -p.py * k, -p.pz * k);
            }
            MatrixStack.Entry e = m.peek();
            float[] v = p.v;
            for (int i = 0; i + 3 < p.q.length; i += 4) {
                for (int c = 0; c < 4; c++) {
                    int o = p.q[i + c] * 8;
                    vc.vertex(e, v[o] * k, v[o + 1] * k, v[o + 2] * k)
                            .color(255, 255, 255, 255)
                            .texture(v[o + 3], v[o + 4])
                            .overlay(OverlayTexture.DEFAULT_UV)
                            .light(light)
                            .normal(e, v[o + 5], v[o + 6], v[o + 7]);
                }
            }
            m.pop();
        }
        return true;
    }
}

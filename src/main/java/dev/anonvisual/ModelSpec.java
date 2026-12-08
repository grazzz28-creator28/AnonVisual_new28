package dev.anonvisual;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Описание 3D-модели персонажа (текстовый файл assets/anonvisual/models3d/ID.txt):
 * tex W H
 * part ИМЯ РОДИТЕЛЬ|- px py pz rx ry rz
 * box ЧАСТЬ u v x y z w h d inflate
 * Размеры в пикселях модели (16 пикселей = 1 блок), как в обычных моделях игры.
 */
public final class ModelSpec {
    public static final class PartDef {
        public final String name, parent;
        public final float[] pivot, rot;

        PartDef(String name, String parent, float[] pivot, float[] rot) {
            this.name = name;
            this.parent = parent;
            this.pivot = pivot;
            this.rot = rot;
        }
    }

    public static final class BoxDef {
        public final String part;
        public final int u, v, w, h, d;
        public final float x, y, z, inflate;

        BoxDef(String part, int u, int v, float x, float y, float z, int w, int h, int d, float inflate) {
            this.part = part;
            this.u = u;
            this.v = v;
            this.x = x;
            this.y = y;
            this.z = z;
            this.w = w;
            this.h = h;
            this.d = d;
            this.inflate = inflate;
        }
    }

    public int texW = 64, texH = 64;
    public final List<PartDef> parts = new ArrayList<>();
    public final List<BoxDef> boxes = new ArrayList<>();

    public static ModelSpec parse(BufferedReader in) throws IOException {
        ModelSpec s = new ModelSpec();
        String line;
        while ((line = in.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] t = line.split("\\s+");
            switch (t[0]) {
                case "tex" -> {
                    s.texW = Integer.parseInt(t[1]);
                    s.texH = Integer.parseInt(t[2]);
                }
                case "part" -> s.parts.add(new PartDef(t[1], t[2].equals("-") ? null : t[2],
                        new float[]{f(t[3]), f(t[4]), f(t[5])}, new float[]{f(t[6]), f(t[7]), f(t[8])}));
                case "box" -> s.boxes.add(new BoxDef(t[1], Integer.parseInt(t[2]), Integer.parseInt(t[3]),
                        f(t[4]), f(t[5]), f(t[6]), Integer.parseInt(t[7]), Integer.parseInt(t[8]), Integer.parseInt(t[9]), f(t[10])));
                default -> throw new IOException("bad line: " + line);
            }
        }
        s.check();
        return s;
    }

    private static float f(String v) {
        return Float.parseFloat(v);
    }

    /** Проверка: родители раньше детей, у каждого куба есть часть, текстура помещается. */
    public void check() throws IOException {
        List<String> seen = new ArrayList<>();
        for (PartDef p : parts) {
            if (p.parent != null && !seen.contains(p.parent)) throw new IOException("parent first: " + p.name);
            if (seen.contains(p.name)) throw new IOException("duplicate " + p.name);
            seen.add(p.name);
        }
        for (BoxDef b : boxes) {
            if (!seen.contains(b.part)) throw new IOException("no part " + b.part);
            if (b.u < 0 || b.v < 0 || b.u + 2 * b.d + 2 * b.w > texW || b.v + b.d + b.h > texH)
                throw new IOException("uv out of texture: " + b.part);
        }
    }
}

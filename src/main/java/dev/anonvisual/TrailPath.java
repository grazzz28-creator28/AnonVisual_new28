package dev.anonvisual;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

/** Пройденный путь игрока или снаряда: из него рисуется плавный след. Не зависит от Minecraft. */
public final class TrailPath {
    private static final double STEP = 0.07; // новая точка не чаще, чем через столько блоков
    private static final double JUMP = 10;   // больший скачок означает телепортацию
    private static final int MAX = 220;

    /** side: единичное направление поперёк движения; phase растёт по мере пути. */
    private record Node(double x, double y, double z, double sideX, double sideZ, double phase, long born) {}

    private final LinkedList<Node> nodes = new LinkedList<>();
    private double[] last;
    private double phase;
    private long seen; // когда в последний раз обновлялось положение

    public void clear() {
        nodes.clear();
        last = null;
    }

    public boolean empty() {
        return nodes.isEmpty();
    }

    /** След погас, и его источник давно не обновлялся: такой путь можно забыть. */
    public boolean finished(long now) {
        return nodes.isEmpty() && now - seen > 500;
    }

    public int length() {
        return nodes.size();
    }

    /** Запоминает текущее положение, если оно заметно изменилось. */
    public void add(double x, double y, double z, long now) {
        seen = now;
        if (last == null) {
            last = new double[]{x, y, z};
            return;
        }
        double dx = x - last[0], dy = y - last[1], dz = z - last[2];
        double moved = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (moved < STEP) return;
        last = new double[]{x, y, z};
        if (moved > JUMP) {
            nodes.clear();
            return;
        }
        double flat = Math.sqrt(dx * dx + dz * dz);
        double sideX = flat > 1e-6 ? -dz / flat : 1;
        double sideZ = flat > 1e-6 ? dx / flat : 0;
        phase += moved * 4;
        nodes.addFirst(new Node(x, y, z, sideX, sideZ, phase, now));
        while (nodes.size() > MAX) nodes.removeLast();
    }

    /** Убирает точки старше life миллисекунд. */
    public void trim(long now, long life) {
        for (Iterator<Node> it = nodes.iterator(); it.hasNext(); ) {
            if (now - it.next().born >= life) it.remove();
        }
    }

    /** Рисует дорожки следа выбранного вида (см. Shapes.trail). */
    public void draw(Draw d, long now, long life, int view, double lift, double width, int rgb) {
        trim(now, life);
        if (nodes.size() < 2) return;
        int tracks = Shapes.trail(view, 0).size();
        for (int track = 0; track < tracks; track++) {
            List<double[]> points = new ArrayList<>(nodes.size());
            List<double[]> look = new ArrayList<>(nodes.size()); // {ширина, яркость}
            for (Node n : nodes) {
                double[] offset = Shapes.trail(view, n.phase).get(track);
                double[] p = {n.x + n.sideX * offset[0], n.y + lift + offset[1], n.z + n.sideZ * offset[0]};
                // рядом с камерой след обрывается, чтобы не мешать обзору
                if (d.distance(p[0], p[1], p[2]) < 0.8) {
                    flush(d, points, look, rgb);
                    continue;
                }
                double k = Math.max(0, 1 - (now - n.born) / (double) life);
                points.add(p);
                look.add(new double[]{width * (0.2 + 0.8 * k), k});
            }
            flush(d, points, look, rgb);
        }
    }

    private static void flush(Draw d, List<double[]> points, List<double[]> look, int rgb) {
        if (points.size() >= 2) {
            double[] widths = new double[points.size()];
            double[] alphas = new double[points.size()];
            for (int i = 0; i < points.size(); i++) {
                widths[i] = look.get(i)[0];
                alphas[i] = look.get(i)[1];
            }
            d.ribbon(points, widths, alphas, rgb, false);
        }
        points.clear();
        look.clear();
    }
}

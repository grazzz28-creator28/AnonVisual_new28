package dev.anonvisual;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** Холст 32 на 32 для рисования меча: кисть, ластик, заливка, отмена, сохранение в PNG. */
public final class SwordCanvas {
    public static final int N = 32;
    private static final int UNDO_LIMIT = 50;

    /** Пиксели в формате ARGB. Прозрачный пиксель равен 0. */
    public final int[] px = new int[N * N];
    private final ArrayDeque<int[]> undo = new ArrayDeque<>();

    public SwordCanvas() {
        loadDefault();
    }

    public static boolean inside(int x, int y) {
        return x >= 0 && y >= 0 && x < N && y < N;
    }

    public int get(int x, int y) {
        return inside(x, y) ? px[y * N + x] : 0;
    }

    public void set(int x, int y, int argb) {
        if (inside(x, y)) px[y * N + x] = argb;
    }

    /** Запоминает состояние перед правкой, чтобы её можно было отменить. */
    public void snapshot() {
        undo.addLast(px.clone());
        while (undo.size() > UNDO_LIMIT) undo.removeFirst();
    }

    public boolean undo() {
        if (undo.isEmpty()) return false;
        System.arraycopy(undo.removeLast(), 0, px, 0, px.length);
        return true;
    }

    public boolean canUndo() {
        return !undo.isEmpty();
    }

    /** Квадратная кисть. Размер 1: один пиксель, 2: 2 на 2, 3: 3 на 3 вокруг точки. argb = 0 стирает. */
    public void brush(int x, int y, int size, int argb) {
        int from = size >= 3 ? -1 : 0;
        int to = size >= 3 ? 1 : size - 1;
        for (int dy = from; dy <= to; dy++) {
            for (int dx = from; dx <= to; dx++) set(x + dx, y + dy, argb);
        }
    }

    /** Линия между двумя точками, чтобы мазок не рвался при быстром движении мыши. */
    public void line(int x0, int y0, int x1, int y1, int size, int argb) {
        int dx = Math.abs(x1 - x0);
        int dy = -Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx + dy;
        int guard = 0;
        while (guard++ < 4 * N) {
            brush(x0, y0, size, argb);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 >= dy) {
                err += dy;
                x0 += sx;
            }
            if (e2 <= dx) {
                err += dx;
                y0 += sy;
            }
        }
    }

    /** Заливка области одного цвета (по сторонам, без диагоналей). */
    public void fill(int x, int y, int argb) {
        if (!inside(x, y)) return;
        int target = get(x, y);
        if (target == argb) return;
        ArrayDeque<int[]> stack = new ArrayDeque<>();
        stack.push(new int[]{x, y});
        while (!stack.isEmpty()) {
            int[] p = stack.pop();
            if (!inside(p[0], p[1]) || get(p[0], p[1]) != target) continue;
            set(p[0], p[1], argb);
            stack.push(new int[]{p[0] + 1, p[1]});
            stack.push(new int[]{p[0] - 1, p[1]});
            stack.push(new int[]{p[0], p[1] + 1});
            stack.push(new int[]{p[0], p[1] - 1});
        }
    }

    public void clear() {
        java.util.Arrays.fill(px, 0);
    }

    public int opaqueCount() {
        int n = 0;
        for (int p : px) if ((p >>> 24) != 0) n++;
        return n;
    }

    /** Простой стальной меч по диагонали, как плоские мечи в игре: рукоять внизу слева, остриё вверху справа. */
    public void loadDefault() {
        clear();
        int steel = 0xFFC8D0DC, light = 0xFFEBF0FA, dark = 0xFF828A9A;
        for (int k = 0; k <= 15; k++) {
            int x = 11 + k, y = 21 - k;
            set(x, y, steel);
            set(x + 1, y, light);
            set(x, y + 1, dark);
        }
        set(27, 5, light);
        set(26, 5, light);
        int gold = 0xFFD6AA40, goldDark = 0xFF9A7326;
        for (int m = -4; m <= 4; m++) {
            set(10 + m, 22 + m, gold);
            set(11 + m, 22 + m, goldDark);
        }
        int wood = 0xFF6E4A32, woodDark = 0xFF4E3322;
        for (int k = 0; k < 4; k++) {
            set(9 - k, 23 + k, wood);
            set(9 - k, 24 + k, woodDark);
        }
        set(4, 27, gold);
        set(5, 27, gold);
        set(4, 28, goldDark);
        set(5, 28, goldDark);
        undo.clear();
    }

    public byte[] toPng() {
        try {
            BufferedImage image = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
            image.setRGB(0, 0, N, N, px, 0, N);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (Exception e) {
            return new byte[0];
        }
    }

    /** Загружает PNG 32 на 32. Возвращает false, если файл не подходит. */
    public boolean fromPng(byte[] data) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(data));
            if (image == null || image.getWidth() != N || image.getHeight() != N) return false;
            image.getRGB(0, 0, N, N, px, 0, N);
            for (int i = 0; i < px.length; i++) if ((px[i] >>> 24) < 8) px[i] = 0;
            undo.clear();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Цвета для палитры редактора. */
    public static List<Integer> palette() {
        int[] rgb = {
                0xFFFFFF, 0xDCE2EC, 0xAEB6C6, 0x7C8498, 0x4A5060, 0x22252E, 0x000000, 0xF2E3C2,
                0xFF4A4A, 0xE02828, 0xA01818, 0xFF8A3C, 0xFFC03A, 0xFFE866, 0xD6AA40, 0x9A7326,
                0x9BE34A, 0x4CC24C, 0x1F8A3C, 0x41D6B4, 0x35D0FF, 0x3F8CFF, 0x2A4FD0, 0x1B2A80,
                0xB06CFF, 0x7A3CD6, 0xFF6CD0, 0xD62A8C, 0x8A5A3C, 0x6E4A32, 0x4E3322, 0xF0B49A};
        List<Integer> list = new ArrayList<>();
        for (int c : rgb) list.add(0xFF000000 | c);
        return list;
    }
}

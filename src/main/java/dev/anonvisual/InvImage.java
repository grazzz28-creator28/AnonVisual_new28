package dev.anonvisual;

import javax.imageio.ImageIO;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** Готовит картинку для окна: читает PNG, JPG, GIF или BMP, плавно уменьшает и отдаёт PNG. */
public final class InvImage {
    private static final long MAX_PIXELS = 64_000_000L;

    private InvImage() {}

    /** Возвращает PNG с длинной стороной не больше max или null, если файл не подходит. */
    public static byte[] prepare(byte[] data, int max) {
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(data));
            if (source == null) return null;
            int w = source.getWidth();
            int h = source.getHeight();
            if (w < 16 || h < 16 || (long) w * h > MAX_PIXELS) return null;
            int[] size = InvMath.fit(w, h, max);
            BufferedImage current = copy(source, w, h);
            // уменьшаем вдвое, пока не подойдём близко: так картинка остаётся гладкой
            while (current.getWidth() / 2 >= size[0] && current.getHeight() / 2 >= size[1]) {
                current = copy(current, current.getWidth() / 2, current.getHeight() / 2);
            }
            if (current.getWidth() != size[0] || current.getHeight() != size[1]) {
                current = copy(current, size[0], size[1]);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(current, "png", out);
            return out.toByteArray();
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static BufferedImage copy(BufferedImage from, int w, int h) {
        BufferedImage to = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        var g = to.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(from, 0, 0, w, h, null);
        g.dispose();
        return to;
    }
}

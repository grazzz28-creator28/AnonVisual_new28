package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Заставка загрузки: светящаяся эмблема сжимается в точку, взрывается облаком частиц, частицы собираются
 * обратно в эмблему, вспышка и тёмная сцена с лучами света. Внизу тонкая полоска загрузки.
 * Рисуется поверх экрана Mojang только из заливок и одной текстуры: шрифты и шейдеры мода при первой загрузке ещё не готовы.
 */
public final class SplashFx {
    private static final Identifier EMBLEM = Identifier.of("anonvisual", "splash_emblem");
    private static boolean emblemTried, emblemOk;
    private static long start = -1;
    private static boolean done;
    private static float shown;
    private static Field[] longs, floats;
    private static Field completeField;
    private static boolean fading;
    private static long fadeStart;
    /** Когда начинается выход: анимация успевает дойти до вспышки и тёмной сцены. */
    private static final float T_END = 7.3f;
    private static final float FADE_TIME = 1.8f;

    /** Точки лица эмблемы в сетке 64x64: x * 64 + y. К ним собираются частицы. */
    private static final int[] PTS = {2713,1368,1696,2453,1961,2601,1888,2538,1626,2900,1897,2773,1507,1426,2898,2534,1830,2086,2335,1702,1490,1235,1624,1954,1362,2529,1761,2662,2215,1454,1491,1429,1361,2269,1106,1504,2021,1708,1698,2706,2778,2079,2840,1687,2770,1434,1516,2961,2834,2333,1363,2204,1828,1178,2835,2144,1579,2272,2838,1509,1569,2017,1428,1517,2456,1767,2518,2467,2342,1112,1958,2271,2409,2661,2457,1302,2206,2592,1568,2540,2963,2474,2669,2452,1450,1171,2011,1957,1242,1618,2643,1447,2708,1495,2406,2542,1554,2142,1233,2469,2020,1513,2151,2208,2412,1559,1433,1176,1510,2541,2149,1573,2596,1625,2602,2336,1497,1110,2471,2905,1700,1555,2714,2139,2516,2402,2407,2400,2153,1508,2085,1686,1365,1619,2657,2517,2278,2965,1453,1685,1642,2014,1960,1109,1431,1707,2331,1894,2275,1644,2332,2273,2024,2334,1710,1512,1105,1237,1572,1635,1451,2583,2650,2593,1827,1575,1577,1820,1238,1496,2211,1367,1823,1769,2532,2212,1755,1819,1703,2466,2535,1886,1768,1578,2604,1760,1364,1511,1821,1682,2776,1442,2015,2401,1637,1636,2141,2477,2772,2606,2080,2140,1441,1303,2277,2513,1560,2390,2387,2455,2841,2075,1822,2594,1236,2203,1955,1444,2150,2595,2899,1557,2967,2580,2148,2458,1446,2019,2012,2774,2394,1617,2771,1306,2025,1505,2391,2968,2077,1948,2337,1169,2451,2213,1430,2476,1681,1366,1639,1558,2644,1494,1241,1621,1704,2656,1765,2280,2478,2470,1299,2649,2663,2581,2147,2837,2833,1172,2710,2472,1758,1449,1640,1107,1493,2013,2646,1766,1369,1956,1705,1885,2709,2343,1239,2665,2582,1824,2341,1556,2577,2087,2468,2584,2711,2084,1576,2645,1498,2389,1305,2520,1950,1623,2414,2408,2450,1892,2449,1440,2473,1701,1114,2270,2393,2386,1833,2146,1763,2404,2214,1177,1826,1643,1425,1445,2081,2712,2599,2664,2536,2344,2670,1831,1757,2903,2216,1891,2515,2465,2537,2659,1514,2464,2078,2522,1638,2388,1370,1113,2585,2410,2964,2647,1571,1688,1832,1174,2769,1697,2530,2707,2962,1297,2904,1641,1111,1952,1240,1581,1689,2082,2668,2586,1298,1699,1646,1234,1108,1884,2217,2392,2385,2539,1756,2642,2777,1427,2207,1580,2143,2666,1300,1432,2775,2088,2339,1622,1764,2475,2579,1506,1570,1889,1561,1893,1301,1829,1515,2605,1304,2641,2660,2521,2667,1896,2267,2018,1633,2969,1634,2842,2016,2076,1706,1518,1959,1949,2340,1645,2454,1632,1684,2897,1683,1562,1620,2205,1762,1448,1574,1883,2268,2279,2405,2906,2597,2338,1582,2839,2281,2152,2705,2023,2648,1170,2210,2598,1173,2514,1895,2276,1553,2022,2970,2528,2345,1452,2403,2902,2836,2089,2531,1947,1951,2145,2413,1825,1709,2533,2901,2966,2209,2519,1759,2600,2411,1489,1443,2578,1890,2083,1887,2658,2603,1690,1492,1953,2274,1175};
    private static final int N = 1200;

    private SplashFx() {}

    /** Вызывается после обычной отрисовки заставки. */
    public static void draw(DrawContext ctx, Object overlay) {
        if (done) return;
        if (Extras.on("classicSplash")) {
            done = true;
            return;
        }
        long now = Util.getMeasuringTimeMs();
        if (start < 0) start = now;
        float t = (now - start) / 1000f;
        float fade = 1f;
        boolean complete = false;
        float progress = 0f;
        try {
            if (longs == null) {
                List<Field> l = new ArrayList<>();
                List<Field> f = new ArrayList<>();
                for (Field field : overlay.getClass().getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) continue;
                    field.setAccessible(true);
                    if (field.getType() == long.class) l.add(field);
                    else if (field.getType() == float.class) f.add(field);
                }
                longs = l.toArray(new Field[0]);
                floats = f.toArray(new Field[0]);
            }
            long max = -1;
            int positive = 0;
            for (Field field : longs) {
                long v = field.getLong(overlay);
                if (v > 0) {
                    positive++;
                    if (v > max) {
                        max = v;
                        completeField = field;
                    }
                }
            }
            // при запуске игры время старта остаётся -1, а время завершения > 0 только после конца загрузки
            if (positive >= 1 && completeField != null) {
                complete = true;
                // не даём обычной заставке закончиться раньше нашей: держим «только что загрузилось»
                if (!fading && t >= T_END) {
                    fading = true;
                    fadeStart = now;
                }
                if (fading) {
                    float p = (now - fadeStart) / (FADE_TIME * 1000f);
                    ctx.fill(0, 0, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), 0xFF000000);
                    net.minecraft.client.gui.screen.Screen screen = MinecraftClient.getInstance().currentScreen;
                    if (screen != null) {
                        try {
                            screen.render(ctx, 0, 0, 0f);
                        } catch (Throwable ignored) {
                        }
                    }
                    if (p >= 1f) {
                        completeField.setLong(overlay, now - 2500);
                        done = true;
                        return;
                    }
                    fade = 1f - UiKit.ease(p);
                }
                completeField.setLong(overlay, now);
            }
            if (floats.length > 0) progress = floats[0].getFloat(overlay);
        } catch (Throwable e) {
            longs = new Field[0];
            floats = new Field[0];
        }
        float target = complete ? 1f : Math.max(0f, Math.min(0.97f, progress));
        shown += (target - shown) * 0.08f;
        if (shown < 0.001f && target > 0) shown = 0.001f;
        scene(ctx, t, fade, shown);
    }

    // ---------------------------------------------------------------- помощники

    private static int argb(int rgb, float a) {
        int al = Math.round(Math.max(0f, Math.min(1f, a)) * 255f);
        return al << 24 | (rgb & 0xFFFFFF);
    }

    private static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static float ease(float v) {
        v = clamp(v);
        return v * v * (3 - 2 * v);
    }

    private static float hash(int i) {
        int x = i * 374761393 + 668265263;
        x = (x ^ (x >>> 13)) * 1274126177;
        x ^= x >>> 16;
        return (x & 0xFFFF) / 65535f;
    }

    private static void rect(DrawContext c, float x0, float y0, float x1, float y1, int rgb, float a) {
        if (a <= 0.004f) return;
        c.fill(Math.round(x0), Math.round(y0), Math.round(x1), Math.round(y1), argb(rgb, a));
    }

    private static void disc(DrawContext c, int cx, int cy, int r, int rgb, float a) {
        UiKit.circle(c, cx, cy, r, rgb, a);
    }

    private static void loadEmblem() {
        if (emblemTried) return;
        emblemTried = true;
        try (InputStream in = SplashFx.class.getResourceAsStream("/assets/anonvisual/textures/gui/splash_emblem.png")) {
            if (in == null) return;
            NativeImage image = NativeImage.read(in);
            NativeImageBackedTexture tex = new NativeImageBackedTexture(image);
            tex.setFilter(true, false);
            MinecraftClient.getInstance().getTextureManager().registerTexture(EMBLEM, tex);
            emblemOk = true;
        } catch (Throwable e) {
            emblemOk = false;
        }
    }

    // ---------------------------------------------------------------- сцена

    private static void scene(DrawContext c, float t, float fade, float progress) {
        int w = c.getScaledWindowWidth();
        int h = c.getScaledWindowHeight();
        float u = h / 270f;
        int cx = w / 2;
        int cy = Math.round(h * 0.46f);
        int size0 = Math.round(h * 0.30f);
        float rmax = h * 0.30f;
        loadEmblem();

        rect(c, 0, 0, w, h, 0x000000, fade);

        // тёмная сцена с лучами и звёздами появляется во время вспышки
        float sc = ease((t - 5.9f) / 0.4f);
        if (sc > 0.01f) {
            c.fillGradient(0, 0, w, h, argb(0x05040F, sc * fade), argb(0x140C34, sc * fade));
            float[][] beams = {{-0.05f, 0.55f, 0.05f, 0.16f, 0.55f}, {0.05f, 0.85f, 0.03f, 0.10f, 0.40f},
                    {-0.15f, 0.30f, 0.08f, 0.22f, 0.30f}};
            for (int k = 0; k < beams.length; k++) {
                float[] b = beams[k];
                float br = 0.75f + 0.25f * (float) Math.sin(t * 0.9f + k * 2);
                for (int y = 0; y < h; y += 2) {
                    float ccx = b[0] * w + y * b[1] * (1f + 0.03f * (float) Math.sin(t * 0.5f + k));
                    float half = b[2] * w * 0.25f + y * b[3] * 0.5f * (h / 270f) * (w / 480f);
                    float fall = (float) Math.pow(1f - (float) y / h, 1.4);
                    int col = mix(0xFF86D8, 0x8B5CFF, Math.min(1f, y / (h * 0.5f)));
                    for (int m = 1; m <= 5; m++) {
                        rect(c, ccx - half * m / 5f, y, ccx + half * m / 5f, y + 2, col, b[4] * 0.16f * fall * br * sc * fade);
                    }
                }
            }
            for (int i = 0; i < 140; i++) {
                float x = (((hash(i * 5) - t * 0.004f * (0.3f + hash(i + 2))) % 1f) + 1f) % 1f * w;
                float y = ((hash(i * 5 + 1) + t * 0.006f * (0.3f + hash(i + 3))) % 1f) * h;
                float tw = 0.3f + 0.7f * (0.5f + 0.5f * (float) Math.sin(t * 2f + i * 1.3f));
                                UiKit.circle(c, x, y, 0.4f + hash(i) * 0.5f, 0xDCD7FF, 0.6f * tw * sc * fade);
            }
        }

        // облако частиц
        float vis = ease((t - 1.55f) / 0.2f) * (1f - ease((t - 5.3f) / 0.8f));
        if (vis > 0.01f) {
            float g = ease((t - 1.6f) / 1.4f);
            for (int i = 0; i < N; i++) {
                float s = hash(i * 3 + 1);
                float ang = hash(i * 3 + 2) * 6.2831855f;
                float rad = (0.12f + 0.88f * (float) Math.pow(s, 0.6)) * rmax * g;
                float a2 = ang + (t - 1.6f) * 0.35f * (1f - s);
                float br = 1f + 0.06f * (float) Math.sin(t * 3f + i);
                float px = cx + (float) Math.cos(a2) * rad * br * 1.15f;
                float py = cy + (float) Math.sin(a2) * rad * br * 0.85f;
                float ci = ease((t - 3.7f - 0.6f * hash(i * 3)) / 1.2f);
                int p = PTS[i % PTS.length];
                float tx = cx + ((p / 64) / 64f - 0.5f) * size0 + (hash(i + 50) - 0.5f) * 1.6f;
                float ty = cy + ((p % 64) / 64f - 0.5f) * size0 + (hash(i + 60) - 0.5f) * 1.6f;
                float x = px + (tx - px) * ci;
                float y = py + (ty - py) * ci;
                float sz = u * (0.8f + hash(i + 7) * 1.0f);
                UiKit.circle(c, x, y, sz * 0.5f + 0.15f, mix(0xB9A6FF, 0xFFFFFF, ci), vis * (0.55f + 0.45f * hash(i + 9)) * fade);
            }
            float bf = (1f - ease((t - 1.8f) / 0.9f)) * ease((t - 1.5f) / 0.2f);
            for (int k = 6; k >= 1; k--) {
                disc(c, cx, cy, Math.round(h * 0.035f * k * (0.6f + 0.4f * ease((t - 1.5f) / 0.4f))),
                        k < 3 ? 0xFFFFFF : 0xB9A6FF, 0.16f * bf * fade);
            }
            for (int k = 4; k >= 1; k--) {
                disc(c, cx, cy, Math.round(h * (0.05f + 0.06f * k) * g) + 2, 0x8B6CFF,
                        0.045f * vis * fade * (1f + 0.3f * (float) Math.sin(t * 4f)));
            }
        }
        float band = ease((t - 2.2f) / 0.5f) * (1f - ease((t - 5.2f) / 0.6f));
        if (band > 0.01f) {
            for (int i = 0; i < 160; i++) {
                float x = ((hash(i) + t * 0.03f * (0.5f + hash(i + 9))) % 1f) * w;
                float y = cy + (hash(i + 4) + hash(i + 14) - 1f) * 0.035f * h;
                rect(c, x, y, x + 1, y + 1, 0xC8BEFF, 0.5f * band * (0.4f + 0.6f * (1f - Math.abs(x - cx) / w)) * fade);
            }
        }

        // эмблема
        float ea;
        float scl;
        if (t < 1.0f) {
            ea = ease(t / 0.5f);
            scl = 1f + 0.03f * (float) Math.sin(t * 5f);
        } else if (t < 1.6f) {
            ea = 1f;
            scl = 1f - ease((t - 1.0f) / 0.6f) * 0.97f;
        } else {
            ea = ease((t - 4.8f) / 1.0f);
            scl = 1f + (t > 5.8f ? 0.04f * (float) Math.sin((t - 4.8f) * 2f) : 0f);
        }
        if (ea > 0.01f && scl > 0.04f) {
            int size = Math.round(size0 * scl);
            for (int k = 6; k >= 1; k--) disc(c, cx, cy, Math.round(size * (0.25f + 0.14f * k)), 0x8B6CFF, 0.04f * ea * fade);
            if (emblemOk) {
                c.drawTexture(RenderLayer::getGuiTextured, EMBLEM, cx - size / 2, cy - size / 2, 0f, 0f, size, size,
                        128, 128, 128, 128, argb(0xFFFFFF, ea * fade));
            } else {
                rect(c, cx - size / 4f, cy - size / 4f, cx + size / 4f, cy + size / 4f, 0xE6C8FF, ea * fade);
            }
        }

        // вспышка
        float fl = ease((t - 5.9f) / 0.35f) * (1f - ease((t - 6.25f) / 1.3f));
        if (fl > 0.01f) c.fillGradient(0, 0, w, h, argb(0xB4C0FF, fl * 0.95f * fade), argb(0x7C6CFF, fl * 0.95f * fade));

        // полоска загрузки
        int bw = Math.max(90, Math.min(180, Math.round(w * 0.24f)));
        int bh = Math.max(2, Math.round(2f * u));
        int bx = cx - bw / 2;
        int by = h - Math.max(14, Math.round(h * 0.06f));
        float v = ease((t - 0.4f) / 0.6f) * fade;
        rect(c, bx + 1, by, bx + bw - 1, by + bh, 0xFFFFFF, 0.14f * v);
        rect(c, bx, by + 1, bx + bw, by + bh - 1, 0xFFFFFF, 0.14f * v);
        int fill = Math.round(bw * progress);
        for (int i = 0; i < fill; i++) rect(c, bx + i, by, bx + i + 1, by + bh, mix(0x8B5CFF, 0xE9DFFF, i / (float) bw), v);
        if (fill > 2) rect(c, bx + fill - 2, by - 1, bx + fill, by + bh + 1, 0xFFFFFF, 0.8f * v);
    }
}

package dev.anonvisual;

import dev.anonvisual.mixin.CreativeAccess;
import dev.anonvisual.mixin.HandledScreenAccess;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.CraftingScreen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemGroups;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * CustomInventory: свой вид инвентаря, сундука и шалкера. Стекло, сплошной цвет или твоя картинка.
 * Другие окна (печь, наковальня, торговля) остаются обычными, чтобы не потерять их кнопки и шкалы.
 */
public final class CustomInventory {
    private static final Identifier IMAGE_ID = Identifier.of("anonvisual", "inventory_background");
    private static final int MAX_SIDE = 900;
    private static final long MAX_FILE = 25L * 1024 * 1024;

    private static NativeImageBackedTexture texture;
    private static boolean loaded;
    private static int texW, texH;
    private static long stamp = Long.MIN_VALUE;
    private static long nextCheck;

    /** Если рисование окна хоть раз упало, функция отключается до перезапуска, а окно остаётся обычным. */
    private static boolean broken;

    private CustomInventory() {}

    private static void fail(Throwable t) {
        if (!broken) t.printStackTrace();
        broken = true;
    }

    public static boolean supports(Screen screen) {
        return !broken && Extras.on("customInventory")
                && (screen instanceof InventoryScreen || screen instanceof GenericContainerScreen
                || screen instanceof ShulkerBoxScreen || screen instanceof CraftingScreen
                || screen instanceof CreativeInventoryScreen);
    }

    /** Надписи окна заменяем везде, кроме творческого инвентаря: у него своя подпись вкладки. */
    public static boolean supportsTitles(Screen screen) {
        return supports(screen) && !(screen instanceof CreativeInventoryScreen);
    }

    /** Где лежит картинка: папка config/anonvisual, файл inventory.png (или jpg, jpeg, gif, bmp). */
    private static Path file() {
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("anonvisual");
        for (String ext : new String[]{"png", "jpg", "jpeg", "gif", "bmp"}) {
            Path candidate = dir.resolve("inventory." + ext);
            if (Files.isRegularFile(candidate)) return candidate;
        }
        return dir.resolve("inventory.png");
    }

    /** Открывает папку, куда кладётся картинка inventory.png / .jpg. */
    public static void openFolder() {
        try {
            Path dir = FabricLoader.getInstance().getConfigDir().resolve("anonvisual");
            Files.createDirectories(dir);
            net.minecraft.util.Util.getOperatingSystem().open(dir.toUri());
        } catch (Exception ignored) {
        }
    }

    /** Принимает картинку, брошенную в меню. Возвращает сообщение для игрока. */
    public static String accept(Path dropped) {
        String name = dropped.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
        int dot = name.lastIndexOf('.');
        String ext = dot < 0 ? "" : name.substring(dot + 1);
        if (ext.equals("webp")) return "WEBP не поддерживается: сохрани картинку как PNG или JPG";
        if (!java.util.List.of("png", "jpg", "jpeg", "gif", "bmp").contains(ext)) return "Это не картинка (нужен PNG или JPG)";
        try {
            Path dir = FabricLoader.getInstance().getConfigDir().resolve("anonvisual");
            Files.createDirectories(dir);
            for (String old : new String[]{"png", "jpg", "jpeg", "gif", "bmp"}) {
                Files.deleteIfExists(dir.resolve("inventory." + old));
            }
            Files.copy(dropped, dir.resolve("inventory." + ext));
            Settings.set("customInventory.style", 2);
            return "Картинка для инвентаря загружена";
        } catch (Exception e) {
            return "Не удалось загрузить картинку";
        }
    }

    /** Рисует фон окна. Возвращает true, если обычный фон рисовать не нужно. */
    public static boolean background(DrawContext context, HandledScreen<?> screen) {
        try {
            return background0(context, screen);
        } catch (Throwable t) {
            fail(t);
            return false;
        }
    }

    private static boolean background0(DrawContext context, HandledScreen<?> screen) {
        if (!supports(screen)) return false;
        HandledScreenAccess a = (HandledScreenAccess) screen;
        int x = a.anonvisual$x();
        int y = a.anonvisual$y();
        int w = a.anonvisual$width();
        int h = a.anonvisual$height();
        int style = Settings.getInt("customInventory.style");
        int tint = Settings.color("customInventory");
        float opacity = Settings.get("customInventory.opacity");

        Glass.capture(context);
        boolean picture = style == 2 && image();
        if (picture) {
            int[] part = InvMath.cover(texW, texH, w, h);
            int alpha = Math.round(255 * Math.max(0.2f, Math.min(1f, opacity)));
            context.drawTexture(RenderLayer::getGuiTextured, IMAGE_ID, x, y, part[0], part[1], w, h,
                    part[2], part[3], texW, texH, (alpha << 24) | 0xFFFFFF);
            // лёгкое затемнение, чтобы предметы и надписи читались на любой картинке
            Glass.fill(context, x, y, w, h, 0.5f, 0x000000, 0.22f);
        } else if (style == 1) {
            Glass.fill(context, x, y, w, h, 10, tint, opacity);
        } else {
            Glass.panel(context, x, y, w, h, 10, tint, 0.10f + 0.25f * opacity, 0.12f + 0.3f * opacity);
        }

        if (screen instanceof CreativeInventoryScreen) creativeTabs(context, screen, x, y, w, h, tint);
        int cells = Settings.getInt("customInventory.slots"); // 0 круглые, 1 квадрат, 2 без фона
        if (cells != 2) {
            float radius = cells == 0 ? 5 : 1;
            for (Slot slot : a.anonvisual$handler().slots) {
                if (!slot.isEnabled()) continue;
                Glass.fill(context, x + slot.x - 1, y + slot.y - 1, 18, 18, radius, 0x000000, 0.28f);
            }
        }
        return true;
    }

    /** Вкладки творческого инвентаря: стеклянные плитки с иконками, выбранная подсвечена. */
    private static void creativeTabs(DrawContext context, HandledScreen<?> screen, int x, int y, int w, int h, int tint) {
        ItemGroup selected = CreativeAccess.anonvisual$tab();
        for (ItemGroup group : ItemGroups.getGroupsToDisplay()) {
            if (!group.shouldDisplay()) continue;
            int column = group.getColumn();
            int tx = x + (group.isSpecial() ? w - 27 * (7 - column) + 1 : 27 * column);
            boolean top = group.getRow() == ItemGroup.Row.TOP;
            int ty = top ? y - 28 : y + h - 4;
            boolean on = group == selected;
            Glass.fill(context, tx, ty, 26, 32, 7, on ? tint : 0x000000, on ? 0.55f : 0.30f);
            // обычный фон рисовал и значки вкладок, поэтому при замене фона их рисуем сами
            context.drawItem(group.getIcon(), tx + 5, ty + (top ? 9 : 7));
        }
        // полоса прокрутки списка предметов
        if (selected != null && selected.hasScrollbar()) {
            float scroll = ((CreativeAccess) screen).anonvisual$scroll();
            Glass.fill(context, x + 174, y + 17, 14, 112, 6, 0x000000, 0.28f);
            Glass.fill(context, x + 175, y + 18 + Math.round(95 * scroll), 12, 15, 5, 0xFFFFFF, 0.55f);
        } else {
            Glass.fill(context, x + 174, y + 17, 14, 112, 6, 0x000000, 0.14f);
        }
    }

    /** Только для творческого инвентаря: фигура игрока на вкладке «Инвентарь». */
    public static void creativeExtras(DrawContext context, HandledScreen<?> screen, int mouseX, int mouseY) {
        try {
            creativeExtras0(context, screen, mouseX, mouseY);
        } catch (Throwable t) {
            fail(t);
        }
    }

    private static void creativeExtras0(DrawContext context, HandledScreen<?> screen, int mouseX, int mouseY) {
        ItemGroup selected = CreativeAccess.anonvisual$tab();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (selected == null || mc.player == null || selected.getType() != ItemGroup.Type.INVENTORY) return;
        HandledScreenAccess a = (HandledScreenAccess) screen;
        int x = a.anonvisual$x();
        int y = a.anonvisual$y();
        Glass.fill(context, x + 72, y + 6, 34, 44, 6, 0x000000, 0.2f);
        net.minecraft.client.gui.screen.ingame.InventoryScreen.drawEntity(context, x + 73, y + 6, x + 105, y + 49, 20,
                0.0625F, mouseX, mouseY, mc.player);
    }

    /** Верстак: стрелка между сеткой крафта и результатом. */
    public static void craftingExtras(DrawContext context, HandledScreen<?> screen) {
        try {
            craftingExtras0(context, screen);
        } catch (Throwable t) {
            fail(t);
        }
    }

    private static void craftingExtras0(DrawContext context, HandledScreen<?> screen) {
        HandledScreenAccess a = (HandledScreenAccess) screen;
        int x = a.anonvisual$x();
        int y = a.anonvisual$y();
        Glass.fill(context, x + 90, y + 40, 18, 3, 1.5f, 0xFFFFFF, 0.45f);
    }

    /** Только для окна инвентаря: рамка под фигурой игрока и стрелка крафта. */
    public static void inventoryExtras(DrawContext context, HandledScreen<?> screen) {
        try {
            inventoryExtras0(context, screen);
        } catch (Throwable t) {
            fail(t);
        }
    }

    private static void inventoryExtras0(DrawContext context, HandledScreen<?> screen) {
        HandledScreenAccess a = (HandledScreenAccess) screen;
        int x = a.anonvisual$x();
        int y = a.anonvisual$y();
        Glass.fill(context, x + 26, y + 8, 49, 70, 6, 0x000000, 0.2f);
        Glass.fill(context, x + 135, y + 33, 11, 3, 1.5f, 0xFFFFFF, 0.45f);
    }

    /** Надписи окна светлым цветом: тёмные стандартные не видны на тёмном стекле. */
    public static void titles(DrawContext context, HandledScreen<?> screen, boolean withPlayerTitle) {
        try {
            titles0(context, screen, withPlayerTitle);
        } catch (Throwable t) {
            fail(t);
        }
    }

    private static void titles0(DrawContext context, HandledScreen<?> screen, boolean withPlayerTitle) {
        HandledScreenAccess a = (HandledScreenAccess) screen;
        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer font = mc.textRenderer;
        int color = Settings.getInt("customInventory.style") == 1
                ? InvMath.textColor(Settings.color("customInventory")) : 0xFFFFFF;
        boolean shadow = color == 0xFFFFFF;
        context.drawText(font, screen.getTitle(), a.anonvisual$titleX(), a.anonvisual$titleY(), color, shadow);
        if (withPlayerTitle && mc.player != null) {
            context.drawText(font, mc.player.getInventory().getDisplayName(), a.anonvisual$invTitleX(),
                    a.anonvisual$invTitleY(), color, shadow);
        }
    }

    /** Загружает картинку игрока и перечитывает её, когда файл изменился. */
    private static boolean image() {
        long now = System.currentTimeMillis();
        if (now < nextCheck) return loaded;
        nextCheck = now + 1500;
        Path file = file();
        long modified;
        try {
            modified = Files.isRegularFile(file) ? Files.getLastModifiedTime(file).toMillis() : -1;
        } catch (Exception e) {
            modified = -1;
        }
        if (modified == stamp) return loaded;
        stamp = modified;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (texture != null) {
            mc.getTextureManager().destroyTexture(IMAGE_ID);
            texture = null;
        }
        loaded = false;
        if (modified < 0) return false;
        try {
            if (Files.size(file) > MAX_FILE) return false;
            byte[] png = InvImage.prepare(Files.readAllBytes(file), MAX_SIDE);
            if (png == null) return false;
            try (InputStream in = new java.io.ByteArrayInputStream(png)) {
                NativeImage image = NativeImage.read(in);
                texW = image.getWidth();
                texH = image.getHeight();
                texture = new NativeImageBackedTexture(image);
            }
            mc.getTextureManager().registerTexture(IMAGE_ID, texture);
            loaded = true;
        } catch (Exception | LinkageError e) {
            loaded = false;
        }
        return loaded;
    }
}

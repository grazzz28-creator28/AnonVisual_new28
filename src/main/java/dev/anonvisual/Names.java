package dev.anonvisual;

import java.util.Map;

/** Английские названия функций для плиток меню; пояснение на русском берётся из описания функции. */
public final class Names {
    private static final Map<String, String> EN = Map.ofEntries(
            Map.entry("island", "Top Island"), Map.entry("fps", "FPS Counter"), Map.entry("coords", "Coordinates"),
            Map.entry("armor", "Armor HUD"), Map.entry("effects", "Potion Effects"), Map.entry("ping", "Ping"),
            Map.entry("clock", "Clock"), Map.entry("speed", "Speed"), Map.entry("direction", "Direction"),
            Map.entry("keys", "Keystrokes"), Map.entry("cps", "CPS Counter"), Map.entry("mouse", "Mouse Buttons"),
            Map.entry("item", "Held Item"), Map.entry("crosshair", "Custom Crosshair"),
            Map.entry("hitParticles", "Hit Particles"), Map.entry("trail", "Player Trail"),
            Map.entry("jumpRing", "Jump Ring"), Map.entry("aura", "Aura"), Map.entry("blockOutline", "Block Outline"),
            Map.entry("watermark", "Watermark"), Map.entry("vignette", "Vignette"),
            Map.entry("lowHealth", "Low Health"), Map.entry("durability", "Durability"),
            Map.entry("sky", "Custom Sky"), Map.entry("clouds", "Cloud Color"), Map.entry("stars", "Stars"),
            Map.entry("dayTime", "Time Changer"), Map.entry("targetHud", "Target HUD"),
            Map.entry("hitCounter", "Combo Counter"), Map.entry("deathMarker", "Death Marker"),
            Map.entry("hotbar", "Glass Hotbar"), Map.entry("hotbarAnim", "Hotbar Animation"),
            Map.entry("optimization", "Optimization"), Map.entry("hands", "Hands & Items"),
            Map.entry("supplies", "Supplies"), Map.entry("pickupLog", "Pickup Log"),
            Map.entry("elytraHud", "Elytra HUD"), Map.entry("freeSlots", "Free Slots"),
            Map.entry("netherCoords", "Nether Coords"), Map.entry("dayCycle", "Day Cycle"),
            Map.entry("saturation", "Saturation"), Map.entry("alerts", "Smart Alerts"), Map.entry("zoom", "Zoom"),
            Map.entry("memory", "Memory"), Map.entry("biome", "Biome"), Map.entry("gameTime", "World Time"),
            Map.entry("session", "Session Timer"), Map.entry("light", "Light Level"), Map.entry("server", "Server Info"),
            Map.entry("xp", "XP Bar"), Map.entry("hitMarker", "Hit Marker"), Map.entry("killEffect", "Kill Effect"),
            Map.entry("cooldowns", "Item Cooldowns"), Map.entry("bowCharge", "Bow Charge"),
            Map.entry("arrowTrail", "Projectile Trail"), Map.entry("critEffect", "Crit Effect"),
            Map.entry("damageNumbers", "Damage Numbers"), Map.entry("landRing", "Landing Wave"),
            Map.entry("footsteps", "Footsteps"), Map.entry("speedLines", "Speed Lines"),
            Map.entry("itemPopup", "Item Popup"), Map.entry("levelUp", "Level Up"),
            Map.entry("keysFix", "Reset Keys"), Map.entry("swing", "Swing Animations"),
            Map.entry("attackRing", "Attack Cooldown"), Map.entry("reach", "Reach Display"),
            Map.entry("waypoints", "Waypoints"), Map.entry("ambient", "Atmosphere"),
            Map.entry("chinaHat", "Hat"), Map.entry("wings", "Wings"), Map.entry("pet", "Companion"),
            Map.entry("cinema", "Cinema Mode"), Map.entry("colorFilter", "Color Filter"),
            Map.entry("damageFlash", "Damage Flash"), Map.entry("swordShow", "Sword Show"), Map.entry("customMenu", "CustomMenu"), Map.entry("friend", "Friend"),
            Map.entry("betterNear", "Better Near"),
            Map.entry("autoCommand", "Auto Command"), Map.entry("freeLook", "Free Look"));

    private Names() {}

    /** Английское название или прежнее, если для функции его нет. */
    public static String en(String id, String fallback) {
        return EN.getOrDefault(id, fallback);
    }
}

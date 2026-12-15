package io.github.rowena151.endoverhaul.enchant;

import java.util.Map;

/**
 * The crystal colour of a Domain City altar (docs/10): it says which enchantment the altar's rune names before anyone
 * reads the rune. Each allow-listed enchantment has its own colour; one from another mod gets a steady colour from its
 * id. A worn rune (a Decaying City's) is a dull grey-violet and a spent altar's crystal is dark. Pure, no game types.
 */
public final class AltarColours {
    private AltarColours() {}

    /** A worn rune: the altar picks at random. */
    public static final int WORN = 0x8A7F99;
    /** A spent altar. */
    public static final int SPENT = 0x2B2433;

    private static final Map<String, Integer> KNOWN = Map.ofEntries(
            Map.entry("minecraft:sharpness", 0xE0383E),
            Map.entry("minecraft:efficiency", 0xF2C230),
            Map.entry("minecraft:protection", 0x4A7CF0),
            Map.entry("minecraft:fire_protection", 0xF07A2A),
            Map.entry("minecraft:blast_protection", 0x8C8C8C),
            Map.entry("minecraft:projectile_protection", 0x3FC7C2),
            Map.entry("minecraft:unbreaking", 0x9B6B3E),
            Map.entry("minecraft:power", 0xB548E0),
            Map.entry("minecraft:looting", 0x3FCF5A),
            Map.entry("minecraft:fortune", 0x2FB8F0),
            Map.entry("minecraft:piercing", 0xE6E6F0),
            Map.entry("minecraft:depth_strider", 0x2A4FA8));

    /** The RGB colour for an enchantment id ("namespace:path"); null means a worn rune. */
    public static int colour(String enchantmentId) {
        if (enchantmentId == null) return WORN;
        Integer known = KNOWN.get(enchantmentId);
        return known != null ? known : fromId(enchantmentId);
    }

    /** A bright, steady colour from an id: hue from its hash, full saturation, high value. */
    static int fromId(String id) {
        float hue = Math.floorMod(id.hashCode() * 0x9E3779B1, 360) / 360f;
        return hsvToRgb(hue, 0.7f, 0.95f);
    }

    static int hsvToRgb(float h, float s, float v) {
        int i = (int) Math.floor(h * 6) % 6;
        float f = h * 6 - (float) Math.floor(h * 6), p = v * (1 - s), q = v * (1 - f * s), t = v * (1 - (1 - f) * s);
        float r, g, b;
        switch (i) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }
}

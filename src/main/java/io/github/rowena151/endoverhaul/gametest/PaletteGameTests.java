package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The End's biomes in the abyss cyan palette (Dec 21): every biome its own fog, none of it red or orange (the Nether's). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class PaletteGameTests {
    private PaletteGameTests() {}

    private static final String[] BIOMES = {"breath_fen", "chorus_grove", "crystal_shelf", "duskcap_forest", "end_wastes", "first_margin",
            "inverted_shelf", "obsidian_wastes", "ribbons", "void_kelp_forest", "deep_shelf", "hushed_shoals", "bone_shoals", "hanging_waters", "weeping_grotto", "lantern_hollow", "crystal_hollow", "deep_breach", "heart_hollow"};

    @GameTest(template = "empty5")
    public static void everyEndBiomeHasItsOwnFogAndNoEmber(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var fogs = new java.util.HashSet<Integer>();
        for (String id : BIOMES) {
            var b = biomes.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, id));
            h.assertTrue(b != null, "no biome " + id);
            var fx = b.getSpecialEffects();
            h.assertTrue(fogs.add(fx.getFogColor()), id + " shares its fog colour with another End biome");
            h.assertTrue(fx.getWaterColor() != 0x3F76E4, id + " still has vanilla's water colour");
            for (int c : new int[] {fx.getFogColor(), fx.getWaterColor(), fx.getWaterFogColor(), fx.getSkyColor()})
                h.assertFalse(ember(c), id + " uses an ember colour #" + Integer.toHexString(c));
        }
        h.succeed();
    }

    /** A saturated red, orange or amber (hue under 50 or over 340 degrees, saturation over 0.35). */
    static boolean ember(int rgb) {
        float[] hsb = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        float hue = hsb[0] * 360;
        return hsb[1] > 0.35F && hsb[2] > 0.15F && (hue < 50 || hue > 340);
    }
}

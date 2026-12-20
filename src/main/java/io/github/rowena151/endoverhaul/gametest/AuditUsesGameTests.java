package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Uses for items an audit (2026-12-17) found useless or one-use: the recipes, Popped Chorus fuel. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class AuditUsesGameTests {
    @GameTest(template = "empty5")
    public static void theNewRecipesExistAndMakeWhatTheySay(GameTestHelper h) {
        Map<String, net.minecraft.world.item.Item> want = Map.ofEntries(
                Map.entry("tether_lead_from_severed_tether", io.github.rowena151.endoverhaul.registry.ModMounts.TETHER_LEAD.get()),
                Map.entry("xp_altar", io.github.rowena151.endoverhaul.registry.ModRift.XP_ALTAR.get().asItem()),
                Map.entry("drift_crystal", io.github.rowena151.endoverhaul.registry.ModShelf.DRIFT_CRYSTAL_ITEM.get()),
                Map.entry("spyglass_from_shelf_crystal", Items.SPYGLASS),
                Map.entry("tinted_glass_from_shelf_crystal", Items.TINTED_GLASS),
                Map.entry("calibrated_sculk_sensor_from_shelf_crystal", Items.CALIBRATED_SCULK_SENSOR),
                Map.entry("amethyst_spyglass_from_shelf_crystal", io.github.rowena151.endoverhaul.registry.ModItems.AMETHYST_SPYGLASS.get()),
                Map.entry("duskcap_stew", io.github.rowena151.endoverhaul.registry.ModFoods.DUSKCAP_STEW.get()),
                Map.entry("crafted_ender_relay", io.github.rowena151.endoverhaul.registry.ModRelay.CRAFTED_ENDER_RELAY_ITEM.get()),
                Map.entry("purpur_block_from_crumbled_purpur", Items.PURPUR_BLOCK),
                Map.entry("purpur_stairs_from_crumbled_purpur_stairs", Items.PURPUR_STAIRS),
                Map.entry("purpur_slab_from_crumbled_purpur_slab", Items.PURPUR_SLAB),
                Map.entry("purpur_pillar_from_crumbled_purpur_pillar", Items.PURPUR_PILLAR));
        List<String> bad = new ArrayList<>();
        want.forEach((id, item) -> {
            var r = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, id));
            if (r.isEmpty()) bad.add("no recipe " + id);
            else if (!r.get().value().getResultItem(h.getLevel().registryAccess()).is(item)) bad.add(id + " makes " + r.get().value().getResultItem(h.getLevel().registryAccess()));
        });
        h.assertTrue(bad.isEmpty(), String.join("; ", bad));
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void poppedChorusFruitBurnsLikeAStick(GameTestHelper h) {
        int t = new ItemStack(Items.POPPED_CHORUS_FRUIT).getBurnTime(RecipeType.SMELTING);
        h.assertTrue(t == EndOverhaulConfig.poppedChorusBurnTicks(), "popped chorus burns " + t + " ticks");
        h.succeed();
    }
}

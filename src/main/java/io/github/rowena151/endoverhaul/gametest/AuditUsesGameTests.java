package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.EnderRelayBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Uses for items an audit (2026-12-17) found useless or one-use: the recipes, the crafted Ender Relay, Popped Chorus fuel. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class AuditUsesGameTests {
    @GameTest(template = "empty5")
    public static void theNewRecipesExistAndMakeWhatTheySay(GameTestHelper h) {
        Map<String, net.minecraft.world.item.Item> want = Map.ofEntries(
                Map.entry("ender_pearl_from_severed_tether", Items.ENDER_PEARL),
                Map.entry("xp_altar", io.github.rowena151.endoverhaul.registry.ModRift.XP_ALTAR.get().asItem()),
                Map.entry("ender_relay", ModRelay.ENDER_RELAY_ITEM.get()),
                Map.entry("drift_crystal", io.github.rowena151.endoverhaul.registry.ModShelf.DRIFT_CRYSTAL_ITEM.get()),
                Map.entry("spyglass_from_shelf_crystal", Items.SPYGLASS),
                Map.entry("tinted_glass_from_shelf_crystal", Items.TINTED_GLASS),
                Map.entry("calibrated_sculk_sensor_from_shelf_crystal", Items.CALIBRATED_SCULK_SENSOR),
                Map.entry("amethyst_spyglass_from_shelf_crystal", io.github.rowena151.endoverhaul.registry.ModItems.AMETHYST_SPYGLASS.get()),
                Map.entry("duskcap_stew", io.github.rowena151.endoverhaul.registry.ModFoods.DUSKCAP_STEW.get()),
                Map.entry("dragon_breath_from_breath_gel", Items.DRAGON_BREATH),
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

    /** A generated Relay cannot be mined and drops nothing; one a player placed mines and drops itself. */
    @GameTest(template = "empty5")
    public static void aPlacedRelayMinesAndAGeneratedOneDoesNot(GameTestHelper h) {
        BlockPos found = new BlockPos(1, 1, 1), placed = new BlockPos(3, 1, 3);
        h.setBlock(found, ModRelay.ENDER_RELAY.get().defaultBlockState());
        h.setBlock(placed, ModRelay.ENDER_RELAY.get().defaultBlockState().setValue(EnderRelayBlock.PLACED, true));
        @SuppressWarnings("removal")
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(h.getBlockState(found).getDestroyProgress(p, h.getLevel(), h.absolutePos(found)) == 0.0F, "a generated Relay can be mined");
        h.assertTrue(h.getBlockState(placed).getDestroyProgress(p, h.getLevel(), h.absolutePos(placed)) > 0.0F, "a placed Relay cannot be mined");
        var ctx = new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(placed)))
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, p.getMainHandItem());
        h.assertTrue(h.getBlockState(placed).getDrops(ctx).stream().anyMatch(s -> s.is(ModRelay.ENDER_RELAY_ITEM.get())), "a placed Relay does not drop itself");
        h.assertTrue(h.getBlockState(found).getDrops(ctx).isEmpty(), "a generated Relay drops something");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
}

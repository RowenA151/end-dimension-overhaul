package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.FirstUrnBlockEntity;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.shelf.CrystalCathedralFeature;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The First's urn pays all its loot table rolled, though a pot has one slot (2026-12-24: the Crystal Cathedral's gave its Drift Crystal 6 times in 20). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class UrnGameTests {
    private static final BlockPos AT = new BlockPos(2, 2, 2);

    private UrnGameTests() {}

    private static FirstUrnBlockEntity urn(GameTestHelper h, ResourceKey<LootTable> table, long seed) {
        if (h.getBlockState(AT).is(ModEndStone.FIRST_URN.get())) h.<FirstUrnBlockEntity>getBlockEntity(AT).clearContent();
        h.setBlock(AT, Blocks.AIR);
        h.setBlock(AT, ModEndStone.FIRST_URN.get());
        FirstUrnBlockEntity urn = h.getBlockEntity(AT);
        urn.setLootTable(table, seed);
        return urn;
    }

    /** Breaks the urn and takes up what it spilled, without the urn itself. */
    private static Map<String, Integer> broken(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(AT);
        level.destroyBlock(at, true);
        List<ItemStack> out = new ArrayList<>();
        for (ItemEntity i : level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(1.5))) {
            if (!i.getItem().is(ModEndStone.FIRST_URN.get().asItem())) out.add(i.getItem().copy());
            i.discard();
        }
        return count(out);
    }

    private static Map<String, Integer> count(List<ItemStack> all) {
        Map<String, Integer> n = new TreeMap<>();
        for (ItemStack s : all) if (!s.isEmpty()) n.merge(s.getItem().toString(), s.getCount(), Integer::sum);
        return n;
    }

    /** Every table of ours an urn could hold, on every layer, spills whole. */
    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void anUrnSpillsAllItsTableRolled(GameTestHelper h) {
        var tables = h.getLevel().getServer().reloadableRegistries();
        LootParams params = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(AT))).create(LootContextParamSets.CHEST);
        int checked = 0;
        for (var id : tables.getKeys(Registries.LOOT_TABLE)) {
            if (!id.getNamespace().equals(EndOverhaul.MODID) || !id.getPath().startsWith("pots/") && !id.getPath().startsWith("chests/")) continue;
            ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, id);
            for (long seed = 1; seed <= 12; seed++) {
                var want = count(tables.getLootTable(key).getRandomItems(params, seed));
                urn(h, key, seed);
                var got = broken(h);
                h.assertTrue(got.equals(want), "an urn with " + id + " rolled " + want + " and spilled " + got);
            }
            checked++;
        }
        h.assertTrue(checked > 30, "only " + checked + " tables checked");
        for (int i = 0; i < 20; i++) {
            urn(h, CrystalCathedralFeature.URN_LOOT, 0);
            var got = broken(h);
            h.assertTrue(got.containsKey(ModShelf.DRIFT_CRYSTAL_ITEM.get().toString()) && got.size() > 1, "a Crystal Cathedral's urn gave " + got);
        }
        h.succeed();
    }

    /** What lies under the first stack outlives a save, comes up for a hopper, and is gone with a clear. */
    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void whatLiesUnderInAnUrnIsKept(GameTestHelper h) {
        var reg = h.getLevel().registryAccess();
        FirstUrnBlockEntity urn = urn(h, CrystalCathedralFeature.URN_LOOT, 5);
        h.assertTrue(urn.getTheItem().is(ModShelf.DRIFT_CRYSTAL_ITEM.get()), "the sure prize isn't on top but " + urn.getTheItem());
        var saved = urn.saveWithoutMetadata(reg);
        urn(h, CrystalCathedralFeature.URN_LOOT, 5);
        var whole = broken(h);
        h.setBlock(AT, ModEndStone.FIRST_URN.get());
        h.<FirstUrnBlockEntity>getBlockEntity(AT).loadWithComponents(saved, reg);
        var after = broken(h);
        h.assertTrue(after.equals(whole), "saved with " + whole + ", loaded with " + after);
        urn = urn(h, CrystalCathedralFeature.URN_LOOT, 5);
        urn.getTheItem();
        urn.clearContent();
        h.assertTrue(broken(h).isEmpty(), "a cleared urn still spilled");
        urn = urn(h, CrystalCathedralFeature.URN_LOOT, 5);
        urn.setTheItem(ItemStack.EMPTY);
        h.assertTrue(!urn.getTheItem().isEmpty() && !urn.getTheItem().is(ModShelf.DRIFT_CRYSTAL_ITEM.get()), "nothing came up under the crystal that was taken: " + urn.getTheItem());
        urn = urn(h, CrystalCathedralFeature.URN_LOOT, 5);
        BlockPos below = AT.below();
        h.setBlock(below, Blocks.HOPPER);
        h.runAfterDelay(120, () -> {
            HopperBlockEntity hopper = h.getBlockEntity(below);
            List<ItemStack> in = new ArrayList<>();
            for (int i = 0; i < hopper.getContainerSize(); i++) in.add(hopper.getItem(i));
            hopper.clearContent();
            h.assertTrue(count(in).equals(whole), "a hopper drew " + count(in) + " of " + whole);
            h.succeed();
        });
    }
}

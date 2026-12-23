package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.enchant.RareVoidEnchants;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.shelf.CrystalCathedralFeature;
import io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Crystal Shelf's Crystal Cathedral (Dec 21): its hall, crown and urn, the way up on foot, and the urn's First-sight prize. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class CathedralGameTests {
    @GameTest(template = "empty27", batch = "cathedral", timeoutTicks = 100)
    public static void theCathedralHasItsHallCrownAndUrnAndAWayUp(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = h.absolutePos(new BlockPos(13, 4, 13));
        List<String> bad = new ArrayList<>();
        for (int seed = 1; seed <= 60; seed++) {
            clear(level, c);
            for (int dx = -14; dx <= 14; dx++)
                for (int dz = -14; dz <= 14; dz++)
                    for (int y = -3; y <= 0; y++) level.setBlock(c.offset(dx, y, dz), Blocks.END_STONE.defaultBlockState(), 2 | 16);
            CrystalCathedralFeature.build(level, RandomSource.create(seed), c);
            String at = " (seed " + seed + ")";
            List<BlockPos> grown = new ArrayList<>(), pots = new ArrayList<>();
            int seats = 0, over = 0;
            for (BlockPos p : BlockPos.betweenClosed(c.offset(-14, -4, -14), c.offset(14, 48, 14))) {
                var s = level.getBlockState(p);
                if (s.is(ModShelf.DRIFT_CRYSTAL.get()) && s.getValue(DriftCrystalBlock.NATURAL)) grown.add(p.immutable());
                if (s.is(Blocks.END_STONE_BRICK_STAIRS)) seats++;
                if (p.getY() == c.getY() + 2 && s.is(ModShelf.SHELF_CRYSTAL.get()) && Math.max(Math.abs(p.getX() - c.getX()), Math.abs(p.getZ() - c.getZ())) == 4) over++;
                if (level.getBlockEntity(p) instanceof DecoratedPotBlockEntity pot) {
                    h.assertTrue(CrystalCathedralFeature.URN_LOOT.equals(pot.getLootTable()), "the urn has the wrong loot table: " + pot.getLootTable() + at);
                    pots.add(p.immutable());
                }
            }
            h.assertTrue(grown.size() == 2, grown.size() + " grown Drift Crystals (want the crown and the one over the urn)" + at);
            BlockPos crown = grown.get(0).getY() > grown.get(1).getY() ? grown.get(0) : grown.get(1), hung = crown == grown.get(0) ? grown.get(1) : grown.get(0);
            h.assertTrue(crown.getY() - c.getY() >= 6 + 22, "the crown is only " + (crown.getY() - c.getY()) + " above the island" + at);
            h.assertTrue(pots.size() == 1, pots.size() + " urns" + at);
            h.assertTrue(level.getBlockState(hung).canSurvive(level, hung), "the crystal over the urn hangs on nothing" + at);
            h.assertTrue(seats >= 1 && over >= 1, seats + " seats free and " + over + " blocks of crystal over the others" + at);
            // on foot from outside the door: near enough to lay a hand on the urn, and by the stair on the crown
            BlockPos urn = pots.get(0);
            int ox = Integer.signum(c.getX() - urn.getX()), oz = Integer.signum(c.getZ() - urn.getZ());
            BlockPos out = c.offset(ox * 11, 1, oz * 11);
            for (BlockPos goal : List.of(urn, crown)) {
                FootPath feet = new FootPath(level);
                var way = feet.find(feet.standing(out, 2), goal, s -> goal.getCenter().distanceTo(new Vec3(s.x() + 0.5, s.y() + 1.62, s.z() + 0.5)) <= 4, 60000);
if (way.path() == null) bad.add("no way on foot to " + goal.subtract(c).toShortString() + ", nearest " + way.best().block().subtract(c).toShortString() + at);
            }
        }
        clear(level, c);
        h.assertTrue(bad.isEmpty(), bad.toString());
        h.succeed();
    }

    private static void clear(ServerLevel level, BlockPos c) {
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-14, -4, -14), c.offset(14, 48, 14)))
            if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void theCathedralUrnAlwaysHoldsFirstSight(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var table = level.getServer().reloadableRegistries().getLootTable(CrystalCathedralFeature.URN_LOOT);
        var sight = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(RareVoidEnchants.FIRST_SIGHT);
        for (int i = 0; i < 20; i++) {
            List<ItemStack> all = new ArrayList<>(table.getRandomItems(new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST)));
            h.assertTrue(all.stream().anyMatch(s -> s.is(Items.ENCHANTED_BOOK)
                    && EnchantmentHelper.getEnchantmentsForCrafting(s).getLevel(sight) == 1), "no First-sight book in " + all);
            h.assertTrue(all.size() >= 2, "the urn holds only " + all);
        }
        h.succeed();
    }
}

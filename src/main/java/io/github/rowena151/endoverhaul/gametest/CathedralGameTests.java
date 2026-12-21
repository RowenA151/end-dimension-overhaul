package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.enchant.RareVoidEnchants;
import io.github.rowena151.endoverhaul.registry.ModGround;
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

/** The Crystal Shelf's Crystal Cathedral (Dec 21): its Undercroft, crown and urn, and the urn's First-sight prize. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class CathedralGameTests {
    @GameTest(template = "empty27", batch = "cathedral", timeoutTicks = 40)
    public static void theCathedralHasItsUndercroftCrownAndUrn(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = h.absolutePos(new BlockPos(13, 4, 13));
        for (int dx = -11; dx <= 11; dx++)
            for (int dz = -11; dz <= 11; dz++)
                for (int y = -3; y <= 0; y++) level.setBlock(c.offset(dx, y, dz), Blocks.END_STONE.defaultBlockState(), 2);
        CrystalCathedralFeature.build(level, RandomSource.create(7), c);
        int grown = 0, slate = 0, pots = 0, highest = Integer.MIN_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-12, -4, -12), c.offset(12, 44, 12))) {
            var s = level.getBlockState(p);
            if (s.is(ModShelf.DRIFT_CRYSTAL.get()) && s.getValue(DriftCrystalBlock.NATURAL)) {
                grown++;
                highest = Math.max(highest, p.getY() - c.getY());
            }
            if (s.is(ModGround.VOID_SLATE.get())) slate++;
            if (level.getBlockEntity(p) instanceof DecoratedPotBlockEntity pot) {
                h.assertTrue(CrystalCathedralFeature.URN_LOOT.equals(pot.getLootTable()), "the urn has the wrong loot table: " + pot.getLootTable());
                pots++;
            }
        }
        h.assertTrue(grown == 2, grown + " grown Drift Crystals (want the crown and the Undercroft's)");
        h.assertTrue(highest >= 5 + 22, "the crown is only " + highest + " above the island");
        h.assertTrue(slate > 40, "only " + slate + " Void Slate in the Undercroft");
        h.assertTrue(pots == 1, pots + " urns");
        h.assertTrue(level.getBlockState(c.above()).isAir() && level.getBlockState(c.above(2)).isAir(), "the Undercroft has no room");
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-12, -4, -12), c.offset(12, 44, 12)))
            if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        h.succeed();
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

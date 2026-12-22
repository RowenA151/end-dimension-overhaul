package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.ShelfHomeConfig;
import io.github.rowena151.endoverhaul.gravity.NearPoi;
import io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock;
import io.github.rowena151.endoverhaul.lift.LiftPadBlockEntity;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import io.github.rowena151.endoverhaul.registry.ModLift;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock;
import io.github.rowena151.endoverhaul.shelf.DriftCrystalBlockEntity;
import io.github.rowena151.endoverhaul.shelf.DriftFields;
import io.github.rowena151.endoverhaul.shelf.ShelfCrystalBudBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Drift fields and Hoard Crystals at home (gameplay audit C): a working placed Drift Crystal holds Suspended End Stone
 * and grows Shelf Crystal Buds slowly for its stored XP; a Hoard Crystal touching a placed Drift Crystal or a Lift Pad
 * feeds it when it runs low, and that XP never spills back out.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class HomeFieldGameTests {
    private static final BlockPos CRYSTAL = new BlockPos(2, 1, 2);

    /** A placed (not grown) Drift Crystal standing on End Stone; null if another batch's Heart or grown field is near. */
    private static DriftCrystalBlockEntity placed(GameTestHelper h) {
        h.setBlock(CRYSTAL.below(), Blocks.END_STONE);
        h.setBlock(CRYSTAL, ModShelf.DRIFT_CRYSTAL.get());
        BlockPos abs = h.absolutePos(CRYSTAL);
        if (DriftFields.heartPowered(h.getLevel(), abs) || DriftFields.inNaturalField(h.getLevel(), abs)) return null;
        return (DriftCrystalBlockEntity) h.getLevel().getBlockEntity(abs);
    }

    /** The short search for Drift Crystals finds what the whole-column one does, in its order, also across chunk and section borders. */
    @GameTest(template = "empty5")
    public static void nearbyCrystalsAreAllFound(GameTestHelper h) {
        for (BlockPos p : new BlockPos[] {CRYSTAL, new BlockPos(4, 4, 4), new BlockPos(0, 2, 4), new BlockPos(4, 1, 0)}) h.setBlock(p, ModShelf.DRIFT_CRYSTAL.get());
        var pois = h.getLevel().getPoiManager();
        int most = 0;
        for (int reach : new int[] {0, 2, 5, 12, 40})
            for (int dx = -20; dx <= 20; dx += 5)
                for (int dy = -16; dy <= 24; dy += 5) {
                    BlockPos from = h.absolutePos(CRYSTAL).offset(dx, dy, -dx / 2);
                    var whole = pois.getInRange(t -> t.is(ModShelf.DRIFT_POI), from, reach, PoiManager.Occupancy.ANY).map(PoiRecord::getPos).toList();
                    var near = NearPoi.within(h.getLevel(), ModShelf.DRIFT_POI, from, reach);
                    h.assertTrue(whole.equals(near), "within " + reach + " of " + from + ": " + near + ", not " + whole);
                    most = Math.max(most, near.size());
                }
        h.assertTrue(most >= 4, "only " + most + " of the four crystals were ever found");
        h.succeed();
    }

    private static void tick(GameTestHelper h, BlockPos rel, int times) {
        for (int i = 0; i < times; i++) {
            BlockState s = h.getBlockState(rel);
            s.randomTick(h.getLevel(), h.absolutePos(rel), h.getLevel().random);
        }
    }

    private static void smallBud(GameTestHelper h, BlockPos bud) {
        h.setBlock(bud.below(), Blocks.END_STONE);
        h.setBlock(bud, ModShelf.SMALL_SHELF_CRYSTAL_BUD.get().defaultBlockState().setValue(ShelfCrystalBudBlock.FACING, Direction.UP));
    }

    @GameTest(template = "empty5", batch = "home_buds")
    public static void aFedPlacedCrystalGrowsBudsSlowlyAndPaysForEachStage(GameTestHelper h) {
        var be = placed(h);
        if (be == null || ShelfHomeConfig.placedBudGrowth() <= 0) { h.succeed(); return; }
        var l = h.getLevel();
        BlockPos bud = new BlockPos(0, 1, 0);
        smallBud(h, bud);
        // Unfed: no field, no growth.
        tick(h, bud, 400);
        h.assertBlockPresent(ModShelf.SMALL_SHELF_CRYSTAL_BUD.get(), bud);
        int cost = ShelfHomeConfig.budXp();
        be.setStoredXp(100);
        h.assertTrue(DriftFields.inPlacedField(l, h.absolutePos(bud)), "a fed placed crystal's field does not reach the bud");
        h.assertTrue(DriftFields.budGrows(l, h.absolutePos(bud)), "a bud in a fed placed field can't grow");
        tick(h, bud, 3000);
        h.assertBlockPresent(ModShelf.SHELF_CRYSTAL_CLUSTER.get(), bud);
        h.assertTrue(be.storedXp() == 100 - 3 * cost, "three stages cost " + (100 - be.storedXp()) + " XP, not " + 3 * cost);
        // Too little stored to pay: the field is on, but the bud waits.
        if (cost > 1) {
            smallBud(h, bud);
            be.setStoredXp(cost - 1);
            h.assertTrue(DriftFields.inPlacedField(l, h.absolutePos(bud)), "a crystal with some XP held no field");
            h.assertFalse(DriftFields.budGrows(l, h.absolutePos(bud)), "a bud grew on XP the crystal didn't have");
            tick(h, bud, 400);
            h.assertBlockPresent(ModShelf.SMALL_SHELF_CRYSTAL_BUD.get(), bud);
            h.assertTrue(be.storedXp() == cost - 1, "a waiting bud took XP");
        }
        be.setStoredXp(0);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "home_stone", timeoutTicks = 60)
    public static void suspendedEndStoneHangsInAFedPlacedFieldAndFallsWhenItGoesOut(GameTestHelper h) {
        var be = placed(h);
        if (be == null || !ShelfHomeConfig.placedHoldsStone()) { h.succeed(); return; }
        be.setStoredXp(100);
        BlockPos stone = new BlockPos(1, 3, 1);
        h.setBlock(stone, ModShelf.SUSPENDED_END_STONE.get());
        h.runAfterDelay(10, () -> {
            h.assertBlockPresent(ModShelf.SUSPENDED_END_STONE.get(), stone);
            be.setStoredXp(0); // the field goes out: the next check lets it fall
            h.assertFalse(DriftFields.holdsStone(h.getLevel(), h.absolutePos(stone)), "an empty placed crystal still holds stone");
            tick(h, stone, 1);
        });
        h.runAfterDelay(14, () -> {
            h.assertBlockNotPresent(ModShelf.SUSPENDED_END_STONE.get(), stone);
            h.killAllEntities();
            h.succeed();
        });
    }

    /** An End Crystal keeps a placed field up for free (stone holds), but buds still need XP in the store; its field takes none. */
    @GameTest(template = "empty5", batch = "home_end_crystal", timeoutTicks = 100)
    public static void anEndCrystalFieldHoldsStoneAndBudsGrowOnlyOnStoredXp(GameTestHelper h) {
        var be = placed(h);
        double range = EndOverhaulConfig.driftEndCrystalRange();
        if (be == null || range <= 0) { h.succeed(); return; }
        var l = h.getLevel();
        BlockPos abs = h.absolutePos(CRYSTAL), bud = new BlockPos(0, 1, 0);
        smallBud(h, bud);
        EndCrystal placed = EntityType.END_CRYSTAL.create(l);
        placed.setShowBottom(false);
        placed.moveTo(abs.getX() + 0.5 + Math.min(range, 2.0), abs.getY(), abs.getZ() + 0.5);
        l.addFreshEntity(placed);
        be.recheckHeart();
        h.runAfterDelay(3, () -> {
            try {
                h.assertTrue(be.endCrystalPowered() && DriftFields.holdsField(l, abs, l.getBlockState(abs)), "the End Crystal did not power the field");
                if (ShelfHomeConfig.placedHoldsStone())
                    h.assertTrue(DriftFields.holdsStone(l, h.absolutePos(new BlockPos(1, 3, 1))), "an End Crystal field does not hold stone");
                h.assertFalse(DriftFields.budGrows(l, h.absolutePos(bud)), "a bud grows in a free field with no XP to pay");
                be.setStoredXp(50);
                if (ShelfHomeConfig.placedBudGrowth() > 0)
                    h.assertTrue(DriftFields.budGrows(l, h.absolutePos(bud)), "stored XP did not let the bud grow");
            } finally {
                placed.discard();
            }
        });
        h.runAfterDelay(60, () -> {
            h.assertTrue(be.storedXp() == 50, "an End Crystal-powered field used stored XP: " + be.storedXp());
            be.setStoredXp(0);
            be.recheckHeart();
            h.succeed();
        });
    }

    private static int orbs(GameTestHelper h, BlockPos rel) {
        return h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(h.absolutePos(rel)).inflate(3)).stream().mapToInt(ExperienceOrb::getValue).sum();
    }

    @GameTest(template = "empty5", batch = "hoard_battery", timeoutTicks = 60)
    public static void aHoardCrystalFeedsAPlacedDriftCrystalWhenItRunsLowAndItsXpNeverSpills(GameTestHelper h) {
        int xp = ShelfHomeConfig.batteryXp(), charges = ShelfHomeConfig.batteryCharges();
        if (xp <= 0 || xp < ShelfHomeConfig.batteryLowXp() || xp > EndOverhaulConfig.driftMaxStoredXp()) { h.succeed(); return; }
        h.setBlock(CRYSTAL.below(), Blocks.END_STONE);
        h.setBlock(CRYSTAL, ModShelf.DRIFT_CRYSTAL.get());
        var be = (DriftCrystalBlockEntity) h.getBlockEntity(CRYSTAL);
        BlockPos hoard = CRYSTAL.east();
        h.setBlock(hoard, ModHoard.HOARD_CRYSTAL.get());
        be.recheckBattery();
        h.runAfterDelay(3, () -> {
            h.assertTrue(be.storedXp() >= xp - 1 && be.storedXp() <= xp, "the Hoard Crystal fed " + be.storedXp() + ", not " + xp);
            h.assertTrue(be.hoardXp() == be.storedXp() && be.spillableXp() == 0, "Hoard XP counted as the player's");
            if (charges > 1) h.assertTrue(h.getBlockState(hoard).getValue(HoardCrystalBlock.DRAWN) == 1, "the Hoard Crystal lost no charge");
            else h.assertBlockPresent(Blocks.END_STONE, hoard);
            h.assertTrue(h.getBlockState(CRYSTAL).getValue(DriftCrystalBlock.FUELED), "a Hoard-fed crystal holds no field");
            // Not low: no draw.
            int before = be.storedXp();
            be.recheckBattery();
            h.runAfterDelay(2, () -> {
                h.assertTrue(be.storedXp() <= before, "a store that wasn't low drew again");
                // The last charge spent turns it back to End Stone.
                if (h.getBlockState(hoard).is(ModHoard.HOARD_CRYSTAL.get()))
                    h.setBlock(hoard, ModHoard.HOARD_CRYSTAL.get().defaultBlockState().setValue(HoardCrystalBlock.DRAWN, charges - 1));
                be.setStoredXp(0);
                be.recheckBattery();
                h.runAfterDelay(2, () -> {
                    h.assertBlockPresent(Blocks.END_STONE, hoard);
                    int hoardPart = be.hoardXp();
                    h.assertTrue(hoardPart > 0, "the last charge fed nothing");
                    be.store(40); // a player's XP on top
                    h.destroyBlock(CRYSTAL);
                    h.runAfterDelay(1, () -> {
                        int spilled = orbs(h, CRYSTAL);
                        h.assertTrue(spilled == 40, "breaking it spilled " + spilled + " XP, not the player's 40");
                        h.killAllEntities();
                        h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "empty5", batch = "hoard_battery_lift", timeoutTicks = 40)
    public static void aHoardCrystalUnderALiftPadFeedsItAndThePadSpillsOnlyPlayerXp(GameTestHelper h) {
        int xp = ShelfHomeConfig.batteryXp();
        if (xp <= 0 || xp > EndOverhaulConfig.liftMaxStoredXp()) { h.succeed(); return; }
        BlockPos pad = new BlockPos(2, 1, 2);
        h.setBlock(pad.below(), ModHoard.HOARD_CRYSTAL.get()); // the pad stands on it
        h.setBlock(pad, ModLift.LIFT_PAD.get());
        var be = (LiftPadBlockEntity) h.getBlockEntity(pad);
        be.recheckBattery();
        h.runAfterDelay(3, () -> {
            h.assertTrue(be.storedXp() == xp && be.hoardXp() == xp, "the Hoard Crystal fed the pad " + be.storedXp() + " (" + be.hoardXp() + " Hoard XP), not " + xp);
            be.store(25);
            h.destroyBlock(pad);
            h.runAfterDelay(1, () -> {
                int spilled = orbs(h, pad);
                h.assertTrue(spilled == 25, "breaking the pad spilled " + spilled + " XP, not the player's 25");
                h.killAllEntities();
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty5", batch = "hoard")
    public static void aPartSpentHoardCrystalKeepsItsChargeUnderSilkTouchAndMinesForItsShare(GameTestHelper h) {
        int charges = ShelfHomeConfig.batteryCharges();
        if (charges < 2) { h.succeed(); return; }
        var level = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2), abs = h.absolutePos(at);
        BlockState half = ModHoard.HOARD_CRYSTAL.get().defaultBlockState().setValue(HoardCrystalBlock.DRAWN, charges / 2);
        h.setBlock(at, half);
        ItemStack silk = new ItemStack(Items.IRON_PICKAXE), plain = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        var drops = Block.getDrops(half, level, abs, null, null, silk);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(ModHoard.HOARD_CRYSTAL_ITEM.get()), "Silk Touch dropped " + drops);
        var kept = drops.get(0).get(DataComponents.BLOCK_STATE);
        h.assertTrue(kept != null && kept.apply(ModHoard.HOARD_CRYSTAL.get().defaultBlockState()).getValue(HoardCrystalBlock.DRAWN) == charges / 2,
                "Silk Touch lost the drawn charges: " + kept);
        int left = HoardCrystalBlock.chargesLeft(half);
        int lo = (int) Math.ceil((double) EndOverhaulConfig.hoardCrystalXpMin() * left / charges), hi = (int) Math.ceil((double) EndOverhaulConfig.hoardCrystalXpMax() * left / charges);
        for (int i = 0; i < 20; i++) {
            int got = half.getExpDrop(level, abs, null, null, plain);
            h.assertTrue(got >= lo && got <= hi, "a half-spent crystal mined for " + got + " XP, not " + lo + " to " + hi);
        }
        h.succeed();
    }
}

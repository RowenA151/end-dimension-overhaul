package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.ChorusHarvest;
import io.github.rowena151.endoverhaul.chorus.ChorusFrondsBlock;
import io.github.rowena151.endoverhaul.chorus.ChorusTreeFeature;
import io.github.rowena151.endoverhaul.chorus.PithLimbBlock;
import io.github.rowena151.endoverhaul.chorus.ChorusType;
import io.github.rowena151.endoverhaul.chorus.Driftvine;
import io.github.rowena151.endoverhaul.chorus.DriftvineBlock;
import io.github.rowena151.endoverhaul.chorus.GroveSproutBlock;
import io.github.rowena151.endoverhaul.chorus.UnstableChorusFlowerBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** T7: chorus harvest, the three types, unstable blinking and fruit, Grove Sprouts with bone meal, pith trees and Driftvine. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class ChorusTypesGameTests {
    private ChorusTypesGameTests() {}

    private static int items(GameTestHelper h, net.minecraft.world.item.Item item) {
        int n = 0;
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(8)))
            if (e.getItem().is(item)) n += e.getItem().getCount();
        return n;
    }

    @GameTest(template = "empty5")
    public static void rightClickingARipeVanillaBudPopsItsFruitAndResetsIt(GameTestHelper h) {
        BlockPos bud = new BlockPos(2, 2, 2);
        h.setBlock(bud.below(), Blocks.END_STONE);
        h.setBlock(bud, Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5));
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        BlockPos abs = h.absolutePos(bud);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.gameMode.useItemOn(p, h.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        BlockState after = h.getBlockState(bud);
        h.assertTrue(after.is(Blocks.CHORUS_FLOWER), "the bud is gone: " + after);
        h.assertTrue(after.getValue(ChorusFlowerBlock.AGE) == EndOverhaulConfig.harvestResetAge(), "the bud was not reset: " + after);
        h.assertTrue(items(h, Items.CHORUS_FRUIT) >= EndOverhaulConfig.harvestFruitMin(), "no chorus fruit popped");
        // An unripe bud is left alone.
        h.assertFalse(ChorusHarvest.harvest(h.getLevel(), abs, after, Direction.UP), "an unripe bud was harvested");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void everyTypeGivesItsOwnFruit(GameTestHelper h) {
        h.assertTrue(ChorusHarvest.fruit(ModChorus.STABILISED_CHORUS_FLOWER.get().defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5), 1)
                .is(io.github.rowena151.endoverhaul.registry.ModItems.STABILISED_CHORUS_FRUIT.get()),
                "a stable bud gives the wrong fruit");
        h.assertTrue(ChorusHarvest.fruit(ModChorus.STABILISED_CHORUS_FLOWER.get().defaultBlockState()
                .setValue(io.github.rowena151.endoverhaul.chorus.StabilisedChorusFlowerBlock.TENDED, true), 1).is(Items.CHORUS_FRUIT), "a tended stable bud gives stable fruit");
        BlockPos bud = new BlockPos(2, 2, 2);
        h.setBlock(bud.below(), Blocks.END_STONE);
        h.setBlock(bud, ModChorus.UNSTABLE_CHORUS_FLOWER.get().defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5));
        h.assertTrue(ChorusHarvest.harvest(h.getLevel(), h.absolutePos(bud), h.getBlockState(bud), Direction.UP), "the unstable bud was not harvested");
        h.assertTrue(items(h, ModChorus.UNSTABLE_CHORUS_FRUIT.get()) >= EndOverhaulConfig.harvestFruitMin(), "no unstable fruit popped");
        BlockPos stab = new BlockPos(0, 2, 0);
        h.setBlock(stab.below(), Blocks.END_STONE);
        h.setBlock(stab, ModChorus.STABILISED_CHORUS_FLOWER.get().defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5));
        h.assertTrue(ChorusHarvest.harvest(h.getLevel(), h.absolutePos(stab), h.getBlockState(stab), Direction.UP), "the stable bud was not harvested");
        for (int i = 0; i < 200 && h.getBlockState(stab).getValue(ChorusFlowerBlock.AGE) < 5; i++)
            h.getBlockState(stab).randomTick(h.getLevel(), h.absolutePos(stab), h.getLevel().random);
        h.assertTrue(h.getBlockState(stab).is(ModChorus.STABILISED_CHORUS_FLOWER.get()) && h.getBlockState(stab).getValue(ChorusFlowerBlock.AGE) == 5,
                "a picked stable bud outside a domain did not ripen again: " + h.getBlockState(stab));
        for (ChorusType t : ChorusType.values()) {
            h.assertTrue(new ItemStack(t.litter()).is(t.litterTag()), t + " litter is not in its tag");
            h.assertTrue(new ItemStack(t.litter()).is(ChorusType.ANY_LITTER), t + " litter is not chorus litter");
            h.assertTrue(ChorusType.of(t.plant().defaultBlockState()) == t && ChorusType.of(t.flower().defaultBlockState()) == t, t + " is not recognised");
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void unstableTipsBlinkButThePlantStaysWhole(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos root = new BlockPos(2, 1, 2);
        h.setBlock(root.below(), Blocks.END_STONE);
        h.setBlock(root, ModChorus.UNSTABLE_CHORUS_PLANT.get());
        h.setBlock(root.above(), ModChorus.UNSTABLE_CHORUS_PLANT.get());
        h.setBlock(root.above(2), ModChorus.UNSTABLE_CHORUS_FLOWER.get().defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5));
        BlockPos abs = h.absolutePos(root);
        int moved = 0;
        for (int i = 0; i < 30; i++) {
            BlockPos flower = null;
            for (BlockPos q : BlockPos.betweenClosed(abs.offset(-1, 0, -1), abs.offset(1, 3, 1)))
                if (level.getBlockState(q).is(ModChorus.UNSTABLE_CHORUS_FLOWER.get())) flower = q.immutable();
            h.assertTrue(flower != null, "the flower vanished");
            if (UnstableChorusFlowerBlock.blink(level, flower, level.random)) moved++;
            int count = 0;
            for (BlockPos q : BlockPos.betweenClosed(abs.offset(-1, 0, -1), abs.offset(1, 3, 1))) {
                BlockState s = level.getBlockState(q);
                if (ChorusType.of(s) == ChorusType.UNSTABLE) {
                    count++;
                    h.assertTrue(s.canSurvive(level, q), "a blink left " + s + " unable to stand at " + q);
                }
            }
            h.assertTrue(count == 3, "the plant has " + count + " blocks after a blink, not 3");
        }
        h.assertTrue(moved > 0, "the tip never blinked");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void unstableFruitThrowsFarAndTheNextHitBlinks(GameTestHelper h) {
        var level = h.getLevel();
        Zombie z = h.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        z.setPersistenceRequired();
        z.setNoAi(true);
        for (BlockPos q : BlockPos.betweenClosed(h.absolutePos(new BlockPos(-1, 0, -1)), h.absolutePos(new BlockPos(5, 6, 5))))
            if (level.getBlockState(q).is(Blocks.BARRIER)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        Vec3 from = z.position();
        new ItemStack(ModChorus.UNSTABLE_CHORUS_FRUIT.get()).finishUsingItem(level, z);
        double far = Math.hypot(z.getX() - from.x, z.getZ() - from.z);
        h.assertTrue(z.hasEffect(ModChorus.UNSTABLE), "no Unstable after the fruit");
        h.assertTrue(far >= 8.0 * 1.0, "the fruit threw only " + far + " blocks (vanilla reaches 8)");
        Zombie hitter = h.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        hitter.setNoAi(true);
        hitter.setPersistenceRequired();
        Vec3 before = z.position();
        z.hurt(level.damageSources().mobAttack(hitter), 1.0F);
        h.assertFalse(z.hasEffect(ModChorus.UNSTABLE), "the hit did not spend Unstable");
        h.assertTrue(z.position().distanceTo(before) > 1.0, "the hit did not blink it away");
        h.assertTrue(z.getDeltaMovement().horizontalDistance() < 0.05, "the hit still knocked it back");
        z.discard();
        hitter.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aSingleSproutGrowsChorusOfItsType(GameTestHelper h) {
        var level = h.getLevel();
        ChorusType[] types = ChorusType.values();
        for (int i = 0; i < types.length; i++) {
            BlockPos at = new BlockPos(i * 2, 2, 2);
            h.setBlock(at.below(), ModBloom.BREATH_MOSS.get());
            h.setBlock(at, types[i].sprout());
            GroveSproutBlock sprout = (GroveSproutBlock) types[i].sprout();
            h.assertTrue(sprout.type() == types[i], "the " + types[i] + " sprout has the wrong type");
            h.assertTrue(sprout.grow(level, h.absolutePos(at), level.random), "the " + types[i] + " sprout did not grow");
            BlockState s = h.getBlockState(at);
            h.assertTrue(ChorusType.of(s) == types[i], "the " + types[i] + " sprout grew " + s);
            h.assertTrue(s.canSurvive(level, h.absolutePos(at)), "the grown chorus can't stand on Breath Moss");
            if (s.hasProperty(io.github.rowena151.endoverhaul.chorus.StabilisedChorusFlowerBlock.TENDED))
                h.assertFalse(s.getValue(io.github.rowena151.endoverhaul.chorus.StabilisedChorusFlowerBlock.TENDED), "a sprout grew Crawler-tended chorus");
            if (s.hasProperty(io.github.rowena151.endoverhaul.chorus.StabilisedChorusPlantBlock.TENDED))
                h.assertFalse(s.getValue(io.github.rowena151.endoverhaul.chorus.StabilisedChorusPlantBlock.TENDED), "a sprout grew Crawler-tended chorus");
        }
        h.succeed();
    }

    /** Clears the barriers round a tree's space; returns the absolute base. */
    private static BlockPos treeSpace(GameTestHelper h, BlockPos base) {
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(base);
        for (BlockPos q : BlockPos.betweenClosed(abs.offset(-14, -1, -14), abs.offset(14, 64, 14)))
            if (level.getBlockState(q).is(Blocks.BARRIER)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        return abs;
    }

    private static void clearTree(GameTestHelper h, BlockPos abs) {
        for (BlockPos q : BlockPos.betweenClosed(abs.offset(-14, 0, -14), abs.offset(14, 64, 14)))
            h.getLevel().setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static int count(GameTestHelper h, BlockPos abs, java.util.function.Predicate<BlockState> what) {
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(abs.offset(-14, 0, -14), abs.offset(14, 64, 14))) if (what.test(h.getLevel().getBlockState(q))) n++;
        return n;
    }

    /** Fails if any part of the tree standing at {@code abs} is not joined, face to face, to its foot. */
    private static void loose(GameTestHelper h, BlockPos abs, String what) {
        var level = h.getLevel();
        java.util.function.Predicate<BlockState> part = s -> s.is(ModChorusWood.CHORUS_PITH.get()) || s.is(Blocks.BUDDING_AMETHYST) || s.is(Blocks.AMETHYST_BLOCK) || ChorusTreeFeature.overhead(s);
        var seen = new java.util.HashSet<BlockPos>(java.util.Set.of(abs));
        var todo = new java.util.ArrayDeque<BlockPos>(seen);
        while (!todo.isEmpty()) {
            BlockPos at = todo.poll();
            for (var d : net.minecraft.core.Direction.values()) {
                BlockPos o = at.relative(d);
                if (o.getY() >= abs.getY() && part.test(level.getBlockState(o)) && seen.add(o)) todo.add(o);
            }
        }
        int all = count(h, abs, part);
        h.assertTrue(all == seen.size(), what + ": " + (all - seen.size()) + " tree blocks float free");
        for (BlockPos p : seen) {
            BlockState s = level.getBlockState(p);
            if (s.is(ModChorusWood.PITH_LIMB.get())) h.assertTrue(PithLimbBlock.joined(level, p, s) == s, what + ": the limb at " + p + " has the wrong arms");
        }
    }

    @GameTest(template = "empty5", batch = "pith_tree_sprouts", timeoutTicks = 100)
    public static void aTwoByTwoOfSproutsGrowsAPithTree(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = new BlockPos(2, 1, 2);
        BlockPos abs = treeSpace(h, base);
        try {
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++) level.setBlock(abs.offset(dx, -1, dz), ModBloom.BREATH_MOSS.get().defaultBlockState(), 2);
            for (int dx = -1; dx <= 0; dx++)
                for (int dz = -1; dz <= 0; dz++) level.setBlock(abs.offset(dx, 0, dz), ModChorus.UNSTABLE_GROVE_SPROUT.get().defaultBlockState(), 2);
            GroveSproutBlock sprout = ModChorus.UNSTABLE_GROVE_SPROUT.get();
            h.assertTrue(sprout.square(level, abs) != null, "the 2x2 was not found");
            h.assertTrue(sprout.grow(level, abs, level.random), "the 2x2 did not grow a tree");
            h.assertTrue(count(h, abs, s -> s.is(ModChorusWood.CHORUS_PITH.get())) > 10, "no pith trunk");
            h.assertTrue(count(h, abs, s -> s.getBlock() instanceof ChorusFrondsBlock && ChorusType.living(s) == ChorusType.UNSTABLE) > 20, "no crown of unstable fronds");
            h.assertTrue(count(h, abs, s -> s.getBlock() instanceof GroveSproutBlock) == 0, "a sprout is left under the tree");
        } finally {
            clearTree(h, abs);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "pith_tree_shapes", timeoutTicks = 100)
    public static void bothShapesGrowLimbsCrownsAndVines(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos abs = treeSpace(h, new BlockPos(2, 1, 2));
        try {
            for (ChorusTreeFeature.Shape shape : ChorusTreeFeature.Shape.values())
                for (ChorusType type : ChorusType.values()) {
                    for (int dx = -4; dx <= 4; dx++)
                        for (int dz = -4; dz <= 4; dz++) level.setBlock(abs.offset(dx, -1, dz), Blocks.END_STONE.defaultBlockState(), 2);
                    int vines = 0;
                    // Vines are a chance per hanging rim frond: 24 trees make one certain.
                    for (int t = 0; t < 24 && vines == 0; t++) {
                        clearTree(h, abs);
                        h.assertTrue(ChorusTreeFeature.grow(level, abs, level.random, type, shape, true), shape + " " + type + " did not grow");
                        h.assertTrue(count(h, abs, s -> s.is(ModChorusWood.PITH_LIMB.get())) > 0, shape + " " + type + " has no limbs");
                        h.assertTrue(count(h, abs, s -> s.getBlock() instanceof ChorusFrondsBlock) > 40, shape + " " + type + " has no crowns");
                        h.assertTrue(count(h, abs, s -> s.getBlock() instanceof ChorusFrondsBlock && ChorusType.living(s) != type) == 0, shape + " " + type + " has another type's fronds");
                        loose(h, abs, shape + " " + type);
                        vines = count(h, abs, s -> s.is(ModChorus.DRIFTVINE.get()) || s.is(ModChorus.DRIFTVINE_PLANT.get()));
                    }
                    h.assertTrue(vines > 0, shape + " " + type + " never hung a Driftvine");
                    clearTree(h, abs);
                }
        } finally {
            clearTree(h, abs);
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void driftvineHangsGrowsBearsBerriesAndShearsToString(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos top = new BlockPos(2, 3, 2);
        h.setBlock(top, ModChorus.PITH_JOINT.get());
        h.setBlock(top.below(), ModChorus.DRIFTVINE.get());
        BlockPos tip = h.absolutePos(top.below());
        BlockState s = level.getBlockState(tip);
        h.assertTrue(s.canSurvive(level, tip), "Driftvine can't hang from a Pith Joint");
        h.assertTrue(s.is(BlockTags.CLIMBABLE), "Driftvine is not climbable");
        s = s.setValue(Driftvine.BERRIES, true);
        level.setBlock(tip, s, 2);
        ((DriftvineBlock) s.getBlock()).performBonemeal(level, level.random, tip, s);
        h.assertFalse(level.getBlockState(tip.below()).getValue(Driftvine.BERRIES), "bone meal grew a segment with berries");
        h.assertBlockPresent(ModChorus.DRIFTVINE_PLANT.get(), top.below());
        h.assertBlockPresent(ModChorus.DRIFTVINE.get(), top.below(2));
        BlockState body = level.getBlockState(tip).setValue(Driftvine.BERRIES, true);
        level.setBlock(tip, body, 2);
        h.assertTrue(level.getLightEmission(tip) > 0, "a ripe segment gives no light");
        Driftvine.pick(null, body, level, tip);
        h.assertFalse(level.getBlockState(tip).getValue(Driftvine.BERRIES), "the berries were not picked");
        h.assertTrue(items(h, ModChorus.DRIFTBERRIES.get()) == 1, "no Driftberries popped");
        var drops = Block.getDrops(level.getBlockState(tip), level, tip, null, null, new ItemStack(Items.SHEARS));
        h.assertTrue(drops.stream().anyMatch(d -> d.is(Items.STRING)), "shears took no string: " + drops);
        h.assertTrue(Block.getDrops(level.getBlockState(tip), level, tip, null, null, ItemStack.EMPTY).isEmpty(), "a bare hand took something from an unripe vine");
        Zombie z = h.spawn(EntityType.ZOMBIE, new BlockPos(0, 1, 0));
        z.setNoAi(true);
        new ItemStack(ModChorus.DRIFTBERRIES.get()).finishUsingItem(level, z);
        h.assertTrue(z.hasEffect(MobEffects.SLOW_FALLING), "Driftberries gave no Slow Falling");
        z.discard();
        h.succeed();
    }

    /** Clearing the trunk's top for a Wyrm's egg once left a frond of a limb's crown floating beside it, in this very tree. */
    @GameTest(template = "empty5", batch = "pith_tree_top", timeoutTicks = 100)
    public static void clearingATreesTopLeavesNoFrondFloating(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos abs = treeSpace(h, new BlockPos(2, 1, 2));
        try {
            for (int dx = -4; dx <= 4; dx++)
                for (int dz = -4; dz <= 4; dz++) level.setBlock(abs.offset(dx, -1, dz), Blocks.END_STONE.defaultBlockState(), 2);
            clearTree(h, abs);
            h.assertTrue(ChorusTreeFeature.grow(level, abs, net.minecraft.util.RandomSource.create(1244), ChorusType.PLAIN, ChorusTreeFeature.Shape.GREAT, true), "the tree did not grow");
            loose(h, abs, "GREAT PLAIN, seed 1244");
        } finally {
            clearTree(h, abs);
        }
        h.succeed();
    }
}

package io.github.rowena151.endoverhaul.gametest;

import java.util.List;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.ScalePileBlock;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModLift;
import io.github.rowena151.endoverhaul.structure.SpireBlueprint;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** T13: the Eyrie Spire's blueprint, the nest's scale piles, and the dragon at rest. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class EyrieGameTests {
    private EyrieGameTests() {}

    private static BlockState at(Map<Long, BlockState> print, BlockPos p) {
        return print.get(p.asLong());
    }

    /**
     * The Spire holds what the design asks for: a lift pad in the lower tower straight under one in the floating upper
     * tower with an open column between, within a pad's reach; the Eyrie Vault in its pod on obsidian; a Cracked Vault cache (no chest, no Overworld furniture); a needle
     * about 45 high; the portal's footprint left open for the frame; and no spawners (no guards).
     */
    @GameTest(template = "empty5")
    public static void theSpireBlueprintHoldsItsParts(GameTestHelper h) {
        for (int v = 0; v < SpireBlueprint.VARIANTS; v++) spireHoldsItsParts(h, SpireBlueprint.get(EndOverhaulConfig.spireDebris(), v), v);
        h.succeed();
    }

    private static void spireHoldsItsParts(GameTestHelper h, Map<Long, BlockState> print, int variant) {
        BlockPos lower = SpireBlueprint.LOWER_PAD, upper = SpireBlueprint.UPPER_PAD;
        h.assertTrue(at(print, lower) != null && at(print, lower).is(ModLift.LIFT_PAD.get()), "no lift pad in the lower tower: " + at(print, lower));
        h.assertTrue(at(print, upper) != null && at(print, upper).is(ModLift.LIFT_PAD.get()), "no lift pad in the upper tower: " + at(print, upper));
        h.assertTrue(lower.getX() == upper.getX() && lower.getZ() == upper.getZ(), "the pads are not one above the other");
        h.assertTrue(upper.getY() - lower.getY() <= EndOverhaulConfig.liftReach(), "the upper pad is out of the lower pad's reach");
        for (int y = lower.getY() + 1; y < upper.getY(); y++) {
            BlockState s = at(print, new BlockPos(lower.getX(), y, lower.getZ()));
            h.assertTrue(s == null || s.isAir(), "the lift column is blocked at y " + y + " by " + s);
        }
        for (int y = 1; y <= 2; y++) {
            BlockState s = at(print, upper.above(y));
            h.assertTrue(s == null || s.isAir() || !s.blocksMotion(), "no headroom over the upper pad at +" + y + ": " + s);
        }
        BlockState vault = at(print, SpireBlueprint.VAULT);
        h.assertTrue(vault != null && vault.is(ModEnchanting.EYRIE_VAULT.get()), "no Eyrie Vault in the pod: " + vault);
        h.assertTrue(at(print, SpireBlueprint.VAULT.below()).is(Blocks.OBSIDIAN), "the vault does not stand on obsidian");
        h.assertTrue(at(print, SpireBlueprint.CACHE) != null && at(print, SpireBlueprint.CACHE).is(ModEnchanting.CRACKED_VAULT.get()),
                "no Cracked Vault cache in the lower tower: " + at(print, SpireBlueprint.CACHE));
        int top = Integer.MIN_VALUE;
        for (Map.Entry<Long, BlockState> e : print.entrySet()) {
            top = Math.max(top, BlockPos.getY(e.getKey()));
            h.assertFalse(e.getValue().is(Blocks.SPAWNER) || e.getValue().is(Blocks.TRIAL_SPAWNER), "a spawner in the Spire");
            // T22c: no shulker boxes to carry off before the fight.
            h.assertFalse(e.getValue().is(net.minecraft.tags.BlockTags.SHULKER_BOXES), "a shulker box in the Spire");
            // Round 3: no Overworld furniture or wood in an End structure.
            h.assertFalse(overworldFurniture(e.getValue()), "variant " + variant + ": Overworld furniture in the Spire: " + e.getValue());
        }
        h.assertTrue(top >= 40 && top <= 50, "variant " + variant + ": the Spire is " + top + " high, not about 45");
        for (int x = SpireBlueprint.PORTAL_DX - 1; x <= SpireBlueprint.PORTAL_DX + 3; x++)
            for (int z = SpireBlueprint.PORTAL_DZ - 1; z <= SpireBlueprint.PORTAL_DZ + 3; z++)
                for (int y = 0; y <= 3; y++) {
                    BlockState s = at(print, new BlockPos(x, y, z));
                    h.assertTrue(s == null || s.isAir(), "the portal's footprint holds " + s + " at " + x + "," + y + "," + z);
                }
    }

    /** Each variant's yard, on either side of the forecourt: paved throughout, clear of the court, nothing hanging in the air, and no two alike. */
    @GameTest(template = "empty5")
    public static void theSpiresYardShowsWhatTheFirstDidThere(GameTestHelper h) {
        java.util.Set<java.util.Collection<BlockState>> seen = new java.util.HashSet<>();
        for (int v = 0; v < SpireBlueprint.VARIANTS; v++)
            for (var spot : io.github.rowena151.endoverhaul.structure.SpireStory.SPOTS) {
                String what = "the yard of variant " + v + " at " + spot;
                Map<Long, BlockState> yard = io.github.rowena151.endoverhaul.structure.SpireStory.yard(v, spot), print = SpireBlueprint.get(EndOverhaulConfig.spireDebris(), v);
                int paved = 0, standing = 0;
                for (Map.Entry<Long, BlockState> e : yard.entrySet()) {
                    BlockPos p = BlockPos.of(e.getKey());
                    h.assertTrue(spot.holds(p.getX(), p.getZ(), 0), what + " reaches out to " + p);
                    h.assertTrue(p.getY() == -1 || at(yard, p.below()) != null, what + ": " + e.getValue() + " hangs at " + p);
                    h.assertFalse(overworldFurniture(e.getValue()), what + " has " + e.getValue());
                    BlockState tower = at(print, p);
                    h.assertTrue(tower == null, what + " is in the way of " + tower + " at " + p);
                    if (p.getY() == -1) paved++;
                    else standing++;
                }
                h.assertTrue(paved == io.github.rowena151.endoverhaul.structure.SpireStory.DEEP * io.github.rowena151.endoverhaul.structure.SpireStory.LONG, what + " has " + paved + " blocks of paving");
                h.assertTrue(standing >= 8, what + " holds only " + standing + " blocks");
                if (spot.equals(io.github.rowena151.endoverhaul.structure.SpireStory.SPOTS.get(0))) h.assertTrue(seen.add(new java.util.HashSet<>(yard.values())), what + " is another's");
            }
        h.succeed();
    }

    /** The lower tower's stair can be climbed on foot, standing: from the lower room's floor to the mid floor, half a block a step. */
    @GameTest(template = "empty5")
    public static void theSpiresStairIsClimbedStanding(GameTestHelper h) {
        for (int v = 0; v < SpireBlueprint.VARIANTS; v++) {
            Climb climb = new Climb(SpireBlueprint.get(0, v));
            double top = climb.highest(new Vec3(SpireBlueprint.OX + 0.5, 4, SpireBlueprint.OZ + 0.5), 10);
            h.assertTrue(top >= 10, "variant " + v + ": from the lower room one gets no higher than " + top + ", the mid floor is at 10");
        }
        h.succeed();
    }

    /** A player's box (0.6 wide, 1.8 high) walked through a blueprint in quarter blocks, stepping up what a player steps up without a jump. */
    private record Climb(Map<Long, BlockState> print) {
        private static final double STEP = 0.25, UP = 0.6;

        double highest(Vec3 from, double enough) {
            java.util.Set<Vec3> seen = new java.util.HashSet<>();
            java.util.ArrayDeque<Vec3> next = new java.util.ArrayDeque<>(java.util.List.of(from));
            double best = from.y;
            while (!next.isEmpty()) {
                Vec3 at = next.poll();
                if (!seen.add(at)) continue;
                best = Math.max(best, at.y);
                if (best >= enough) return best;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    Vec3 to = stand(at.x + d.getStepX() * STEP, at.y + UP, at.z + d.getStepZ() * STEP);
                    if (to == null || to.y < from.y || hits(to) || to.y > at.y && hits(new Vec3(at.x, to.y, at.z))) continue;
                    if (to.y < at.y && hits(new Vec3(to.x, at.y, to.z))) continue;
                    next.add(to);
                }
            }
            return best;
        }

        /** Where the feet rest at (x, z), on the highest thing under them no higher than {@code max}; null over a drop. */
        private Vec3 stand(double x, double max, double z) {
            double top = Double.NEGATIVE_INFINITY;
            for (var b : boxes(new net.minecraft.world.phys.AABB(x - 0.3, max - 2, z - 0.3, x + 0.3, max, z + 0.3))) if (b.maxY <= max) top = Math.max(top, b.maxY);
            return top == Double.NEGATIVE_INFINITY ? null : new Vec3(x, top, z);
        }

        private boolean hits(Vec3 feet) {
            return !boxes(new net.minecraft.world.phys.AABB(feet.x - 0.3, feet.y, feet.z - 0.3, feet.x + 0.3, feet.y + 1.8, feet.z + 0.3).deflate(1e-4)).isEmpty();
        }

        private java.util.List<net.minecraft.world.phys.AABB> boxes(net.minecraft.world.phys.AABB in) {
            java.util.List<net.minecraft.world.phys.AABB> out = new java.util.ArrayList<>();
            for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(in.minX, in.minY - 1, in.minZ), BlockPos.containing(in.maxX, in.maxY, in.maxZ))) {
                BlockState s = print.get(p.asLong());
                if (s == null) continue;
                for (var b : s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, p).toAabbs()) if (b.move(p).intersects(in)) out.add(b.move(p));
            }
            return out;
        }
    }

    /** Overworld furniture and wood, which no End structure holds (Rowen, Round 3); chorus wood and mod blocks are fine. */
    static boolean overworldFurniture(BlockState s) {
        if (s.is(Blocks.CHEST) || s.is(Blocks.TRAPPED_CHEST) || s.is(Blocks.BARREL) || s.is(Blocks.LECTERN) || s.is(Blocks.BOOKSHELF)
                || s.is(Blocks.CHISELED_BOOKSHELF) || s.is(Blocks.BREWING_STAND) || s.is(Blocks.CRAFTING_TABLE)
                || s.is(net.minecraft.tags.BlockTags.WOOL_CARPETS) || s.is(net.minecraft.tags.BlockTags.BEDS) || s.is(net.minecraft.tags.BlockTags.CANDLES)
                || s.is(net.minecraft.tags.BlockTags.BANNERS)) return true;
        boolean vanilla = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace().equals("minecraft");
        return vanilla && (s.is(net.minecraft.tags.BlockTags.PLANKS) || s.is(net.minecraft.tags.BlockTags.LOGS) || s.is(net.minecraft.tags.BlockTags.WOODEN_SLABS)
                || s.is(net.minecraft.tags.BlockTags.WOODEN_STAIRS) || s.is(net.minecraft.tags.BlockTags.WOODEN_FENCES));
    }

    /** Scale piles stack to three layers by placing more on them, and need ground under them. */
    @GameTest(template = "empty5")
    public static void scalePilesStackToThree(GameTestHelper h) {
        BlockPos p = new BlockPos(2, 1, 2);
        var block = ModDragon.SCALE_PILE.get();
        h.setBlock(p, block.defaultBlockState());
        var player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        for (int i = 2; i <= 3; i++) {
            BlockPos abs = h.absolutePos(p);
            var ctx = new BlockPlaceContext(h.getLevel(), player, InteractionHand.MAIN_HAND, new ItemStack(block),
                    new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
            BlockState here = h.getLevel().getBlockState(abs);
            h.assertTrue(here.canBeReplaced(ctx), "a pile of " + here.getValue(ScalePileBlock.LAYERS) + " takes no more scales");
            h.setBlock(p, block.getStateForPlacement(ctx));
            h.assertTrue(h.getBlockState(p).getValue(ScalePileBlock.LAYERS) == i, "not " + i + " layers");
        }
        BlockPos abs = h.absolutePos(p);
        var full = new BlockPlaceContext(h.getLevel(), player, InteractionHand.MAIN_HAND, new ItemStack(block),
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        h.assertFalse(h.getLevel().getBlockState(abs).canBeReplaced(full), "a full pile took a fourth layer");
        h.assertFalse(block.defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(new BlockPos(2, 3, 2))), "a pile floats on air");
        h.succeed();
    }

    /** A Scale Pile broken without Silk Touch gives exactly one Dragon Scale (any layer count); Silk Touch takes the pile. */
    @GameTest(template = "empty5")
    public static void aScalePileGivesOneDragonScaleUnlessSilkTouched(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2);
        for (int layers = 1; layers <= 3; layers++) {
            h.setBlock(at, ModDragon.SCALE_PILE.get().defaultBlockState().setValue(ScalePileBlock.LAYERS, layers));
            var drops = net.minecraft.world.level.block.Block.getDrops(h.getBlockState(at), level, h.absolutePos(at), null, null,
                    new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE));
            h.assertTrue(drops.size() == 1 && drops.get(0).is(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get())
                    && drops.get(0).getCount() == 1, "a " + layers + "-layer pile dropped " + drops);
        }
        ItemStack silk = new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE);
        silk.enchant(level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
        var drops = net.minecraft.world.level.block.Block.getDrops(h.getBlockState(at), level, h.absolutePos(at), null, null, silk);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(ModDragon.SCALE_PILE_ITEM.get()), "Silk Touch on a pile dropped " + drops);
        h.succeed();
    }

    /**
     * The dragon at rest: calm, it stays curled on its perch with a player nearby (only an attack stirs it), gets up
     * quietly when its sit is over, and a player stepping onto its perch provokes it awake.
     */
    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void theDragonAtRestStaysPutUnlessProvoked(GameTestHelper h) {
        ClusterDragon d = h.spawn(ModDragon.CLUSTER_DRAGON.get(), new BlockPos(2, 20, 2));
        d.setNoAi(true);
        d.setPersistenceRequired();
        BlockPos origin = h.absolutePos(new BlockPos(2, 1, 2));
        d.setFightOrigin(origin);
        d.neverStirForTests(); // its random stir (dragonStirChance) would get it up now and then: not what this tests
        d.restNow();
        var p = h.makeMockServerPlayerInLevel();
        p.getAbilities().instabuild = false;
        p.getAbilities().invulnerable = false;
        p.moveTo(origin.getX() + 20.5, origin.getY(), origin.getZ() + 0.5);
        h.assertTrue(d.calm(), "a fresh dragon is not calm");
        h.runAfterDelay(45, () -> {
            h.assertTrue(d.isResting(), "a player " + 20 + " blocks off woke the calm dragon");
            d.calmTurnDueNow();
            h.runAfterDelay(25, () -> {
                h.assertFalse(d.isResting(), "it did not get up when its sit was over");
                h.assertTrue(d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.TAKEOFF, "it got up into "
                        + d.getPhaseManager().getCurrentPhase().getPhase() + ", not a takeoff");
                h.assertTrue(d.calm(), "getting up provoked it");
                d.restNow();
                p.moveTo(origin.getX() + 1.5, origin.getY(), origin.getZ() + 0.5);
                h.runAfterDelay(25, () -> {
                    h.assertFalse(d.calm(), "a player on its perch did not provoke it");
                    h.assertFalse(d.isResting(), "a player on its perch did not wake it");
                    p.discard();
                    d.discard();
                    h.succeed();
                });
            });
        });
    }

    /**
     * Its temper (docs/05): it sleeps while no one is near, gets up to look at a visitor, stands over one who comes close
     * and growls, all without a fight; whoever sneaks is noticed later, and its eyes follow them.
     */
    @GameTest(template = "empty5", batch = "dragon_temper", timeoutTicks = 100)
    public static void aCalmDragonNoticesAVisitorAndWarnsThemOff(GameTestHelper h) {
        ClusterDragon d = h.spawn(ModDragon.CLUSTER_DRAGON.get(), new BlockPos(2, 70, 2));
        d.setNoAi(true);
        d.setPersistenceRequired();
        d.setFightOrigin(h.absolutePos(new BlockPos(2, 1, 2)).offset(0, 200, 0)); // no one is on its perch; high up, away from other tests' players
        List.copyOf(h.getLevel().players()).forEach(o -> { if (o.distanceTo(d) < 128) o.discard(); }); // finished tests leave theirs lying about; this batch runs alone
        var p = h.makeMockServerPlayerInLevel();
        p.setShiftKeyDown(true);
        p.moveTo(d.getX() + 40, d.getY(), d.getZ());
        d.restNow();
        d.lookAround(h.getLevel());
        h.assertTrue(d.mood() == io.github.rowena151.endoverhaul.dragon.DragonMood.ASLEEP && d.watching() == null, "sneaking 40 blocks off, it took them as " + d.mood());
        p.setShiftKeyDown(false);
        d.lookAround(h.getLevel());
        h.assertTrue(d.isStirring() && d.watching() == p, "it did not get up for a visitor, or looks at " + d.watching());
        p.moveTo(d.getX() + 10, d.getY(), d.getZ());
        d.lookAround(h.getLevel());
        h.assertTrue(d.mood() == io.github.rowena151.endoverhaul.dragon.DragonMood.WARN && d.watching() == p && d.calm(), "10 blocks off it took them as " + d.mood());
        d.provoke();
        d.lookAround(h.getLevel());
        h.assertTrue(d.mood() == io.github.rowena151.endoverhaul.dragon.DragonMood.FIGHTING, "provoked, it is " + d.mood());
        p.discard();
        d.discard();
        h.succeed();
    }

    /** A calm dragon that has had its look at someone standing 18 blocks off lies down again: vanilla's scan would breathe on them. */
    @GameTest(template = "empty5", batch = "dragon_visitor", timeoutTicks = 200)
    public static void aCalmDragonLeavesAVisitorWhoKeepsOffAlone(GameTestHelper h) {
        ClusterDragon d = h.spawn(ModDragon.CLUSTER_DRAGON.get(), new BlockPos(2, 70, 2));
        d.setPersistenceRequired();
        d.setFightOrigin(h.absolutePos(new BlockPos(2, 1, 2)).offset(0, 200, 0));
        List.copyOf(h.getLevel().players()).forEach(o -> { if (o.distanceTo(d) < 128) o.discard(); }); // finished tests leave theirs lying about; this batch runs alone
        var p = h.makeMockServerPlayerInLevel();
        p.getAbilities().instabuild = false;
        p.getAbilities().invulnerable = false;
        p.setNoGravity(true);
        p.moveTo(d.getX() + 18, d.getY() + 2, d.getZ());
        d.neverStirForTests();
        d.restNow();
        h.runAfterDelay(45, () -> d.stirNow(20)); // once its sit has begun
        h.onEachTick(() -> h.assertTrue(d.calm() && d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.SITTING_SCANNING,
                "it turned on them: " + d.getPhaseManager().getCurrentPhase().getPhase()));
        h.runAfterDelay(150, () -> {
            h.assertTrue(d.isResting(), "it did not lie down again");
            p.discard();
            d.discard();
            h.succeed();
        });
    }
}

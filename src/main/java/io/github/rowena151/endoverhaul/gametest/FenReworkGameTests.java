package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.fen.FenSiltBlock;
import io.github.rowena151.endoverhaul.fen.Rookery;
import io.github.rowena151.endoverhaul.fen.VoidTearsLift;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Breath Fen rework (change plan Dec 20): the Rookery Stack and its tear-fall lift, sealed tears, the home tear pond. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FenReworkGameTests {
    private FenReworkGameTests() {}

    private static BlockPos floor(GameTestHelper h, int r, int up) {
        var level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(13, 3, 13));
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-r, -3, -r), base.offset(r, -1, r))) level.setBlock(q, Blocks.END_STONE.defaultBlockState(), 2);
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-r - 2, 0, -r - 2), base.offset(r + 2, up, r + 2)))
            if (!level.getBlockState(q).isAir()) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        return base;
    }

    private static void clear(GameTestHelper h, BlockPos base, int r, int up) {
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-r - 2, -3, -r - 2), base.offset(r + 2, up, r + 2)))
            if (!h.getLevel().getBlockState(q).isAir()) h.getLevel().setBlock(q, Blocks.AIR.defaultBlockState(), 2);
    }

    @GameTest(template = "empty27", timeoutTicks = 120)
    public static void aRookeryStackHasLedgesATopPoolAndASealedTearFallThatLifts(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = floor(h, 8, 30);
        h.assertTrue(Rookery.build(level, base, level.random, Direction.EAST, true), "the Stack was not built");
        int height = 0;
        while (height < 40 && !level.getBlockState(base.above(height)).isAir()) height++;
        h.assertTrue(height >= 18, "the Stack is " + height + " tall");
        h.assertTrue(level.getBlockState(base.above(height - 2)).is(ModFen.FEN_SILT.get()), "no silt pool on top");
        int moss = 0;
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-6, 1, -6), base.offset(6, height, 6)))
            if (level.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModBloom.BREATH_MOSS.get())) moss++;
        h.assertTrue(moss >= 6, "the Stack has " + moss + " ledge moss");
        BlockPos fall = base.offset(3, 8, 0);
        h.assertTrue(level.getFluidState(fall).getType().isSame(ModFluids.VOID_TEARS.get()), "no tear-fall on the east side");
        h.assertTrue(VoidTearsLift.sealed(level, fall), "the tear-fall is not sealed");
        h.assertTrue(VoidTearsLift.column(level, fall) >= 18, "the tear-fall is only " + VoidTearsLift.column(level, fall) + " tall");
        var pig = h.spawn(net.minecraft.world.entity.EntityType.PIG, h.relativePos(fall));
        h.assertTrue(VoidTearsLift.lift(level, fall, pig) && pig.getDeltaMovement().y > 0, "the tear-fall does not lift");
        pig.discard();
        level.updateNeighborsAt(fall.east(), Blocks.STONE); // something disturbs it: the tears spill sideways, and it must go on lifting
        h.runAfterDelay(60, () -> {
            h.assertTrue(VoidTearsLift.fall(level, fall, 3), "the tear-fall stops lifting once it spills");
            // A dead fen dries the foot pool: the column above it must stay sealed, or touching it would carry you home.
            io.github.rowena151.endoverhaul.fen.FenSiltBlock.settle(level, base.offset(4, -2, 0), true);
            h.assertTrue(level.getBlockState(base.offset(4, -1, 0)).isAir(), "the foot pool did not dry");
            h.assertTrue(VoidTearsLift.sealed(level, base.offset(3, 0, 0)), "the tear-fall over a dried foot pool is not sealed");
            clear(h, base, 8, 30);
            h.succeed();
        });
    }

    /** A wide pool (2026-12-22): dug in flat ground it holds its tears when disturbed, dries whole and fills whole. */
    @GameTest(template = "empty27", timeoutTicks = 120)
    public static void aWidePoolHoldsItsTearsAndDriesAndFillsWhole(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = floor(h, 9, 8);
        int[] ground = new int[256], solid = new int[256];
        java.util.Arrays.fill(ground, base.getY() - 1);
        java.util.Arrays.fill(solid, 24);
        int x0 = base.getX() - 8, z0 = base.getZ() - 8;
        for (BlockPos q : BlockPos.betweenClosed(new BlockPos(x0, base.getY() - 6, z0), new BlockPos(x0 + 15, base.getY() - 1, z0 + 15)))
            level.setBlock(q, Blocks.END_STONE.defaultBlockState(), 2);
        var settings = new io.github.rowena151.endoverhaul.terrain.FenPool.Settings(6, 6, 3, 1, 14, 1);
        var shape = io.github.rowena151.endoverhaul.terrain.FenPool.shape(settings, ground, solid, 8, 8, -1, new java.util.Random(4)::nextDouble);
        h.assertTrue(shape != null && shape.cells() >= 60, "no wide pool on flat ground: " + (shape == null ? 0 : shape.cells()));
        io.github.rowena151.endoverhaul.fen.FenFeature.fill(level, x0, z0, shape, true);
        BlockPos start = null;
        for (int k = 0; k < 256; k++) {
            if (shape.depth()[k] == 0) continue;
            BlockPos top = new BlockPos(x0 + k / 16, shape.level(), z0 + k % 16);
            if (start == null) start = top.below(shape.depth()[k]);
            level.updateNeighborsAt(top, Blocks.STONE);
            level.scheduleTick(top, ModFluids.VOID_TEARS.get(), 1);
        }
        BlockPos silt = start;
        h.runAfterDelay(60, () -> {
            for (boolean dry : new boolean[] {false, true, false}) {
                if (dry || level.getBlockState(silt).getValue(io.github.rowena151.endoverhaul.fen.FenSiltBlock.DRY)) {
                    int n = io.github.rowena151.endoverhaul.fen.FenSiltBlock.settle(level, silt, dry).size();
                    h.assertTrue(n == shape.cells(), n + " of the pool's " + shape.cells() + " columns turned");
                }
                for (int k = 0; k < 256; k++)
                    for (int y = shape.level() - 4; y <= shape.level() + 1; y++) {
                        BlockPos q = new BlockPos(x0 + k / 16, y, z0 + k % 16);
                        boolean want = !dry && y <= shape.level() && y > shape.level() - shape.depth()[k];
                        h.assertTrue(want == !level.getFluidState(q).isEmpty(), (want ? "no tears" : "tears") + " at " + q + (dry ? " in a dry pool" : ""));
                    }
            }
            h.succeed();
        });
    }

    /** An old trunk (Dec 23) reaches from bank to bank over the pool and lets the tears under it be; none lies where a bank is missing. */
    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void anOldTrunkBridgesAPool(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = floor(h, 9, 8);
        int[] ground = new int[256], solid = new int[256];
        java.util.Arrays.fill(ground, base.getY() - 1);
        java.util.Arrays.fill(solid, 24);
        int x0 = base.getX() - 8, z0 = base.getZ() - 8;
        for (BlockPos q : BlockPos.betweenClosed(new BlockPos(x0, base.getY() - 6, z0), new BlockPos(x0 + 15, base.getY() - 1, z0 + 15)))
            level.setBlock(q, Blocks.END_STONE.defaultBlockState(), 2);
        var settings = new io.github.rowena151.endoverhaul.terrain.FenPool.Settings(4, 4, 3, 1, 14, 0);
        var shape = io.github.rowena151.endoverhaul.terrain.FenPool.shape(settings, ground, solid, 8, 8, -1, new java.util.Random(4)::nextDouble);
        h.assertTrue(shape != null, "no pool on flat ground");
        io.github.rowena151.endoverhaul.fen.FenFeature.fill(level, x0, z0, shape, true);
        int[] none = new int[256];
        java.util.Arrays.fill(none, io.github.rowena151.endoverhaul.terrain.FenPool.NONE);
        var r = net.minecraft.util.RandomSource.create(4);
        h.assertFalse(io.github.rowena151.endoverhaul.fen.FenGrowth.trunk(level, r, x0, z0, shape, none, -1, true), "a trunk lies on a pool with no banks");
        h.assertTrue(io.github.rowena151.endoverhaul.fen.FenGrowth.trunk(level, r, x0, z0, shape, ground, -1, true), "no trunk over a pool with level banks");
        int dry = 0, over = 0;
        for (int k = 0; k < 256; k++) {
            BlockPos q = new BlockPos(x0 + k / 16, shape.level() + 1, z0 + k % 16);
            if (!level.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_PITH.get())) continue;
            if (shape.depth()[k] == 0) dry++;
            else {
                over++;
                h.assertFalse(level.getFluidState(q.below()).isEmpty(), "no tears under the trunk at " + q);
            }
        }
        h.assertTrue(dry == 4 && over >= 3, "the trunk lies on " + dry + " blocks of bank and over " + over + " of tears");
        clear(h, base, 9, 8);
        h.succeed();
    }

    /** A pool of tears swims like water (Rowen 2026-12-22): sprinting under the surface is swimming, and a deep pool doesn't push you out. */
    @GameTest(template = "empty27", timeoutTicks = 40)
    public static void aDeepPoolOfTearsIsForSwimming(GameTestHelper h) {
        var level = h.getLevel();
        for (BlockPos p : BlockPos.betweenClosed(4, 2, 4, 10, 8, 10)) {
            boolean wall = p.getY() == 2 || p.getX() == 4 || p.getX() == 10 || p.getZ() == 4 || p.getZ() == 10;
            h.setBlock(p, wall ? io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE.get() : ModFluids.VOID_TEARS_BLOCK.get());
        }
        BlockPos in = h.absolutePos(new BlockPos(7, 4, 7));
        h.assertTrue(VoidTearsLift.sealed(level, in), "the pool is not sealed");
        var p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        p.moveTo(in.getX() + 0.5, in.getY(), in.getZ() + 0.5);
        h.assertFalse(VoidTearsLift.lift(level, in, p), "a deep pool lifts you out of it");
        p.setSprinting(true);
        p.baseTick();
        p.baseTick(); // the eyes' fluid is known a tick later
        p.updateSwimming();
        h.assertTrue(p.isSwimming(), "sprinting under the tears is not swimming");
        var pig = h.spawn(net.minecraft.world.entity.EntityType.PIG, new BlockPos(7, 4, 7));
        h.assertFalse(pig.canSwimInFluidType(ModFluids.VOID_TEARS_TYPE.get()), "a mob would float on the tear sea for good");
        h.succeed();
    }

    /** A fall stays sealed however tall it is, while it runs back down, and with a slab in it: nobody in it is carried home. */
    @GameTest(template = "empty27", timeoutTicks = 40)
    public static void aTallOrBrokenTearFallIsStillSealed(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos ground = h.absolutePos(new BlockPos(5, 40, 5)), top = ground.above(90); // over the sea's level
        level.setBlock(ground, Blocks.STONE.defaultBlockState(), 2);
        var falling = ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState().setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 8);
        for (int i = 1; i <= 90; i++) level.setBlock(ground.above(i), falling, 2);
        boolean tall = VoidTearsLift.sealed(level, top);
        level.setBlock(ground.above(20), Blocks.STONE_SLAB.defaultBlockState(), 2);
        boolean slab = VoidTearsLift.sealed(level, top);
        for (int i = 1; i <= 40; i++) level.setBlock(ground.above(i), Blocks.AIR.defaultBlockState(), 2);
        boolean open = VoidTearsLift.sealed(level, top), end = VoidTearsLift.sealed(level, ground.above(41));
        for (int i = 0; i <= 90; i++) level.setBlock(ground.above(i), Blocks.AIR.defaultBlockState(), 2);
        h.assertTrue(tall, "a fall 90 tall is not sealed");
        h.assertTrue(slab, "a fall over a slab is not sealed");
        h.assertTrue(open && end, "a fall still running down is not sealed");
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 40)
    public static void tearsOverTheVoidAreNotSealed(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(5, 10, 5));
        level.setBlock(at, ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState(), 2);
        h.assertFalse(VoidTearsLift.sealed(level, at) && level.getBlockState(at.below()).isAir(), "tears over air count as sealed");
        level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 40)
    public static void aHomeTearPondFillsOnlyInAHeartsZone(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = floor(h, 4, 4);
        BlockPos[] silt = {base.below(), base.below().east(), base.below().south(), base.below().east().south()};
        for (BlockPos s : silt) level.setBlock(s, ModFen.FEN_SILT.get().defaultBlockState(), 2);
        level.setBlock(silt[0].above(), ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState(), 2);
        // No life: it never fills.
        for (int i = 0; i < 100; i++) h.assertFalse(FenSiltBlock.homePond(level, silt[3], level.random), "a home pond filled with no life");
        BlockPos heart = h.absolutePos(new BlockPos(12, 1, 12));
        String dim = level.dimension().location().toString();
        HeartRegistry.get(level.getServer()).add(dim, heart);
        try {
            boolean filled = false;
            for (int i = 0; i < 400 && !filled; i++) filled = FenSiltBlock.homePond(level, silt[3], level.random);
            h.assertTrue(filled, "a home pond in a Heart's zone never filled");
            h.assertTrue(level.getFluidState(silt[3].above()).getType().isSame(ModFluids.VOID_TEARS.get()), "no tears over the filled silt");
        } finally {
            HeartRegistry.get(level.getServer()).remove(dim, heart);
        }
        clear(h, base, 4, 4);
        h.succeed();
    }
}

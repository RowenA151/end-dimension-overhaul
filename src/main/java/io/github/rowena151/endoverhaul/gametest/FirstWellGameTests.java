package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.Cairns;
import io.github.rowena151.endoverhaul.first.FirstRole;
import io.github.rowena151.endoverhaul.first.WellLife;
import io.github.rowena151.endoverhaul.first.Wells;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import io.github.rowena151.endoverhaul.structure.FirstWellPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The First's wells (V1-G): the well site, building a cairn, a rite, the arrival court, and wayfinding to wells. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FirstWellGameTests {
    private FirstWellGameTests() {}

    private static final BlockPos CENTRE = new BlockPos(13, 1, 13);

    /** End Stone ground over the whole test area at relative y 0. */
    private static void ground(GameTestHelper h) {
        for (int x = 0; x < 27; x++)
            for (int z = 0; z < 27; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
                // The test world's own hills can stand over the test area: clear the sky over it.
                for (int y = 14; y < 48; y++) {
                    BlockPos p = h.absolutePos(new BlockPos(x, y, z));
                    if (!h.getLevel().getBlockState(p).isAir()) h.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                }
            }
    }

    /** A bare well (3x3 of Void Well round a Heart) at the centre, its rim one over the ground. */
    private static WellHeartBlockEntity well(GameTestHelper h) {
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) h.setBlock(CENTRE.offset(x, 0, z), ModFirst.VOID_WELL.get());
        h.setBlock(CENTRE, ModFirst.WELL_HEART.get());
        WellHeartBlockEntity be = (WellHeartBlockEntity) h.getBlockEntity(CENTRE);
        be.settle(h.getLevel());
        return be;
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aWellSiteHasItsWellStarterCairnsAndNoHouses(GameTestHelper h) {
        ground(h);
        BlockPos heart = h.absolutePos(CENTRE);
        var piece = new FirstWellPiece(heart, h.getLevel().getSeed(), false);
        var level = h.getLevel();
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), piece.getBoundingBox(),
                new ChunkPos(heart), heart);
        h.assertBlockPresent(ModFirst.WELL_HEART.get(), CENTRE);
        int wells = 0;
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) if (h.getBlockState(CENTRE.offset(x, 0, z)).is(ModFirst.VOID_WELL.get())) wells++;
        h.assertTrue(wells == 8, "the Heart has " + wells + " of 8 well blocks round it");
        var starters = piece.starters();
        h.assertTrue(!starters.isEmpty() && starters.size() <= EndOverhaulConfig.wellStarterCairns(), "the well has " + starters.size() + " starter cairns");
        for (var s : starters) {
            BlockPos base = heart.offset(s.dx(), 0, s.dz());
            int target = Cairns.targetHeight(s.kind());
            for (int i = 0; i < Cairns.starterHeight(s); i++)
                h.assertTrue(level.getBlockState(base.above(i)).equals(Cairns.blockFor(s.kind(), i, target, base.getX(), base.getZ())),
                        "starter cairn at " + base + " level " + i + " is " + level.getBlockState(base.above(i)) + " (below " + level.getBlockState(base.below())
                                + ", below2 " + level.getBlockState(base.below(2)) + ", hm " + level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, base.getX(), base.getZ()) + ", starters " + starters + ")");
        }
        // No houses: nothing stands more than four blocks over the well's rim anywhere on the site, but the Waymast (Dec 21).
        int[] mast = piece.layout().mast();
        for (BlockPos p : BlockPos.betweenClosed(h.absolutePos(new BlockPos(0, 6, 0)), h.absolutePos(new BlockPos(26, 13, 26))))
            if (!level.getBlockState(p).isAir() && (mast == null || Math.abs(p.getX() - heart.getX() - mast[0]) > 1 || Math.abs(p.getZ() - heart.getZ() - mast[1]) > 1))
                h.fail("something built tall at " + p + ": " + level.getBlockState(p));
        // Lived-in ground (2026-12-18): worn footpaths out past the apron and the small markers.
        int markers = 0;
        for (BlockPos p : BlockPos.betweenClosed(h.absolutePos(new BlockPos(0, 0, 0)), h.absolutePos(new BlockPos(26, 5, 26)))) {
            var st = level.getBlockState(p);
            // No village (Rowen, 2026-12-22): no crops, no street or door lamps, no slate-tiled roofs.
            if (st.is(Blocks.CHORUS_PLANT) || st.is(Blocks.SOUL_LANTERN) || st.is(Blocks.LANTERN) || st.is(io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE_TILES.get()))
                h.fail("a well site has a village's " + st + " at " + p);
            if (st.is(Blocks.END_ROD) || st.is(Blocks.PURPUR_SLAB) || st.is(Blocks.BONE_BLOCK) && !level.getBlockState(p.below()).is(Blocks.PURPUR_PILLAR)) markers++;
        }
        // The paths: every column they cross on open natural ground is trodden, and there are some. (How many lie past the
        // apron depends on how far out the site's things stand: a close-set site can have none, so that is not asserted.)
        int[] worn = pathBlocks(h, piece, heart);
        if (EndOverhaulConfig.wellPaths()) {
            h.assertTrue(worn[2] == 0, "the well's paths left " + worn[2] + " of their columns untrodden");
            h.assertTrue(worn[0] >= 3, "the well has " + worn[0] + " worn path blocks (" + worn[1] + " past its apron)");
        }
        if (EndOverhaulConfig.wellGroundMarkers() > 0) h.assertTrue(markers >= 1, "the well has no small markers");
        // The Heart learns its starters as its own cairns.
        Cairns.get(level).seed(level, heart);
        h.assertTrue(Cairns.get(level).stacks(heart).size() == starters.size(), "the Heart took on " + Cairns.get(level).stacks(heart).size() + " of "
                + starters.size() + " starters");
        Cairns.get(level).forget(heart);
        h.succeed();
    }

    /** The footpaths run on under a ruin's half arch (2026-12-22: a path cell under its springing stones was left bare). */
    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void footpathsRunUnderARuinedArch(GameTestHelper h) {
        BlockPos heart = h.absolutePos(CENTRE);
        var level = h.getLevel();
        int built = 0;
        for (long seed = 0; seed < 400 && built < 16; seed++) {
            var piece = new FirstWellPiece(heart, seed, false);
            if (piece.layout().fragments().stream().noneMatch(f -> f[2] == 0)) continue;
            for (BlockPos p : BlockPos.betweenClosed(h.absolutePos(new BlockPos(0, 1, 0)), h.absolutePos(new BlockPos(26, 25, 26)))) // the last site
                if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
            ground(h);
            piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), piece.getBoundingBox(),
                    new ChunkPos(heart), heart);
            int[] worn = pathBlocks(h, piece, heart);
            h.assertTrue(worn[2] == 0, "seed " + seed + ": the paths left " + worn[2] + " of their columns untrodden");
            built++;
        }
        h.assertTrue(built == 16, "only " + built + " sites had a ruined arch");
        h.succeed();
    }

    /**
     * Nothing a well site plans is built onto or into a starter cairn (2026-12-20: a footpath crossing a cairn took its
     * End Stone top for open ground and paved it, so the site test failed where the grid happened to put the Heart). A
     * layout-level check over thousands of Heart positions and all three ages, and the two Hearts that failed in CI.
     */
    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void nothingOnASiteIsBuiltOntoAStarterCairn(GameTestHelper h) {
        long seed = h.getLevel().getSeed();
        java.util.List<BlockPos> hearts = new java.util.ArrayList<>(java.util.List.of(new BlockPos(-8866840, -59, 3526808), new BlockPos(-8358571, -59, -575713)));
        java.util.Random r = new java.util.Random(20261220L);
        for (int i = 0; i < 3000; i++) hearts.add(new BlockPos(r.nextInt(20_000_000) - 10_000_000, -59, r.nextInt(20_000_000) - 10_000_000));
        int checked = 0;
        for (BlockPos heart : hearts)
            for (var age : io.github.rowena151.endoverhaul.lattice.FirstWellSites.Age.values()) {
                var piece = new FirstWellPiece(heart, seed, false, age);
                var cairns = new java.util.HashSet<Long>();
                for (var s : piece.starters()) cairns.add(BlockPos.asLong(s.dx(), 0, s.dz()));
                for (int[] c : piece.footprint())
                    if (cairns.contains(BlockPos.asLong(c[0], 0, c[1])))
                        h.fail(age + " well at " + heart + " builds onto its starter cairn at " + c[0] + ", " + c[1] + " (starters " + piece.starters() + ")");
                checked++;
            }
        h.assertTrue(checked == hearts.size() * 3, "checked " + checked + " sites");
        h.succeed();
    }

    /**
     * The footpaths, counted on the piece's own path columns ({@link FirstWellPiece#pathCells}) only, so the old-paving
     * fragments never count: {paved anywhere, paved past the apron, left untrodden}, where
     * "untrodden" is a path column whose ground (one under the Heart) is still plain open natural End Stone.
     */
    static int[] pathBlocks(GameTestHelper h, FirstWellPiece piece, BlockPos heart) {
        var level = h.getLevel();
        var seen = new java.util.HashSet<Long>();
        int paved = 0, past = 0, untrodden = 0;
        for (int[] c : piece.pathCells()) {
            if (!seen.add(BlockPos.asLong(c[0], 0, c[1]))) continue;
            BlockPos p = heart.offset(c[0], -1, c[1]);
            var st = level.getBlockState(p);
            if (!level.getBlockState(p.above()).isAir()) continue; // something stands there: a path passes round it
            if (st.is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND)) untrodden++;
            else if (st.is(io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get()) || st.is(Blocks.END_STONE_BRICKS)
                    || st.is(io.github.rowena151.endoverhaul.registry.ModEndStone.CRACKED_END_STONE_BRICKS.get())
                    || st.is(io.github.rowena151.endoverhaul.registry.ModGround.COBBLED_VOID_SLATE.get())) {
                paved++;
                if (Math.hypot(c[0], c[1]) > 5.5) past++;
            }
        }
        return new int[] {paved, past, untrodden};
    }

    // Its own batch: the Echo Shard test's well, on a plot nearby, would set this First mourning and break off its work.
    @GameTest(template = "empty27", batch = "first_builds", timeoutTicks = 900)
    public static void aFirstGathersABlockAndSetsItOnACairn(GameTestHelper h) {
        ground(h);
        WellHeartBlockEntity be = well(h);
        var level = h.getLevel();
        BlockPos heart = h.absolutePos(CENTRE);
        Cairns c = Cairns.get(level);
        c.forget(heart);
        // A cairn begun on natural ground, and a "build" of planks the First must never touch.
        BlockPos base = h.absolutePos(new BlockPos(19, 1, 13));
        level.setBlock(base, Cairns.blockFor(0, 0, Cairns.targetHeight(0), base.getX(), base.getZ()), 3);
        var stack = c.adopt(heart, base, FirstWellSites.CAIRN, Cairns.targetHeight(0), 1);
        h.setBlock(new BlockPos(8, 1, 8), Blocks.OAK_PLANKS);
        var planks = c.adopt(heart, h.absolutePos(new BlockPos(8, 2, 8)), FirstWellSites.CAIRN, 4, 0);
        h.assertFalse(c.place(level, heart, planks, null), "a cairn was raised on a player's planks");
        c.forget(heart);
        c.adopt(heart, base, FirstWellSites.CAIRN, stack.target, 1);
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(16, 1, 13));
        f.setRole(FirstRole.GATHERER);
        be.adopt(f);
        f.hurry(WellLife.BuildGoal.class);
        h.succeedWhen(() -> {
            var s = c.stacks(heart).get(0);
            h.assertTrue(s.built >= 2, "the cairn still stands " + s.built + " high");
            h.assertTrue(level.getBlockState(base.above()).equals(Cairns.blockFor(0, 1, s.target, base.getX(), base.getZ())), "the wrong block was set");
            c.forget(heart);
        });
    }

    /** A First that stands on its own cairn, or on a plot, leaves no sculk there: they could not build on. Beside it, it does. */
    @GameTest(template = "empty27", batch = "first_trail", timeoutTicks = 100)
    public static void aFirstLeavesNoSculkOnItsOwnCairn(GameTestHelper h) {
        ground(h);
        WellHeartBlockEntity be = well(h);
        var level = h.getLevel();
        BlockPos heart = h.absolutePos(CENTRE);
        Cairns c = Cairns.get(level);
        c.forget(heart);
        BlockPos base = h.absolutePos(new BlockPos(19, 1, 13)), plot = h.absolutePos(new BlockPos(19, 1, 17)), open = h.absolutePos(new BlockPos(19, 1, 9));
        BlockState stone = Cairns.blockFor(0, 0, Cairns.targetHeight(0), base.getX(), base.getZ());
        level.setBlock(base, stone, 3);
        c.adopt(heart, base, FirstWellSites.CAIRN, Cairns.targetHeight(0), 1);
        c.addPlot(heart, plot);
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(16, 1, 13));
        be.adopt(f);
        f.setNoAi(true);
        for (int i = 0; i < 40; i++)
            for (BlockPos at : new BlockPos[] {base.above(), plot, open}) {
                f.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                f.trail();
            }
        h.assertTrue(level.getBlockState(base).equals(stone) && level.getBlockState(base.above()).isAir(), "sculk on its cairn: " + level.getBlockState(base) + " under " + level.getBlockState(base.above()));
        h.assertTrue(level.getBlockState(plot.below()).is(Blocks.END_STONE) && level.getBlockState(plot).isAir(), "sculk on a plot");
        h.assertTrue(level.getBlockState(open.below()).is(Blocks.SCULK) || level.getBlockState(open).is(Blocks.SCULK_VEIN), "no sculk where it may be");
        c.forget(heart);
        f.discard();
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aRiteAtAGrownTotemBringsSomething(GameTestHelper h) {
        ground(h);
        well(h);
        var level = h.getLevel();
        BlockPos heart = h.absolutePos(CENTRE);
        Cairns c = Cairns.get(level);
        c.forget(heart);
        h.assertTrue(c.riteTotem(level, heart) == null, "a well with no totem has a rite totem");
        BlockPos base = h.absolutePos(new BlockPos(13, 1, 19));
        int target = Cairns.targetHeight(FirstWellSites.TOTEM), built = Math.max(3, EndOverhaulConfig.riteMinTotem());
        for (int i = 0; i < built; i++) level.setBlock(base.above(i), Cairns.blockFor(FirstWellSites.TOTEM, i, target, base.getX(), base.getZ()), 3);
        var totem = c.adopt(heart, base, FirstWellSites.TOTEM, target, built);
        h.assertTrue(c.riteTotem(level, heart) == totem, "the grown totem is not the rite's");
        String brought = WellLife.perform(level, totem.top(), level.getRandom());
        h.assertTrue(brought != null && EndOverhaulConfig.riteOutputs().containsKey(brought), "the rite brought " + brought);
        var near = new AABB(totem.top()).inflate(3);
        boolean came = !level.getEntitiesOfClass(ItemEntity.class, near).isEmpty()
                || !level.getEntitiesOfClass(io.github.rowena151.endoverhaul.mote.VoidMote.class, near).isEmpty();
        h.assertTrue(came, "nothing came at the totem (" + brought + ")");
        c.forget(heart);
        h.succeed();
    }

    /**
     * The arrival court (the cut Lattice Gates' stones): every form, every turn, builds a court with a Wayfinder stone
     * and a builders' urn, and nothing in it is a doorway (no portal block of any kind, no standing frame).
     */
    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void anArrivalCourtHasAWayfinderStoneAndNoDoorway(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(13, 16, 13));
        java.util.Set<Integer> forms = new java.util.HashSet<>();
        for (int turn = 0; turn < 4; turn++) {
            // Seeds walked until every form has been built at least once over the four turns.
            long seed = level.getSeed() + turn * 7919L;
            var piece = new io.github.rowena151.endoverhaul.structure.ArrivalCourtPiece(o, seed, turn);
            for (int k = 0; k < 64 && forms.contains(formOf(piece)) && forms.size() < 3; k++)
                piece = new io.github.rowena151.endoverhaul.structure.ArrivalCourtPiece(o, seed + k + 1, turn);
            forms.add(formOf(piece));
            var box = piece.getBoundingBox();
            for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                    var clip = new net.minecraft.world.level.levelgen.structure.BoundingBox(cx << 4, level.getMinBuildHeight(), cz << 4, (cx << 4) + 15, level.getMaxBuildHeight(), (cz << 4) + 15);
                    piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), clip, new ChunkPos(cx, cz), o);
                }
            int rods = 0, pots = 0;
            for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                var st = level.getBlockState(p);
                if (st.is(net.minecraft.tags.BlockTags.PORTALS) || st.is(io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_PORTAL.get()))
                    h.fail("turn " + turn + ": a portal block in the court at " + p);
                if (st.is(net.minecraft.world.level.block.Blocks.END_ROD) && io.github.rowena151.endoverhaul.lift.EndRodUses.onWayfinderStone(level, p)) rods++;
                if (st.is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get())) pots++;
                // A standing frame would be crying obsidian or obsidian three high on the avenue's middle line.
            }
            h.assertTrue(rods == 1, "turn " + turn + ": " + rods + " Wayfinder stones in the court, not one");
            h.assertTrue(pots == 1, "turn " + turn + ": " + pots + " urns in the court, not one");
            h.assertTrue(level.getBlockState(o.below()).isSolid(), "turn " + turn + ": no floor at the court's middle");
            for (int y = 0; y <= 3; y++)
                for (int a = -1; a <= 2; a++) {
                    BlockPos p = o.offset(turn == 0 ? a : turn == 2 ? -a : 0, y, turn == 1 ? a : turn == 3 ? -a : 0);
                    if (!level.getBlockState(p).isAir()) h.fail("turn " + turn + ": the way through is blocked at " + p + " by " + level.getBlockState(p));
                }
        }
        h.assertTrue(forms.size() == 3, "only forms " + forms + " were built");
        h.succeed();
    }

    private static int formOf(io.github.rowena151.endoverhaul.structure.ArrivalCourtPiece p) {
        return p.formForTest();
    }

    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void wayfindingLeadsToTheNextWell(GameTestHelper h) {
        var level = h.getLevel();
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(2, 1, 2));
        f.setRole(FirstRole.WAYFINDER);
        BlockPos at = f.blockPosition();
        var want = EndLattice.wells(level.getSeed()).near(at.getX(), at.getZ(), EndOverhaulConfig.wellWayfinderRange()).stream()
                .filter(s -> s.distance(at.getX(), at.getZ()) >= EndOverhaulConfig.rodWayfinderIgnoreWithin() && Wells.stands(level, s)).findFirst().orElse(null);
        BlockPos to = io.github.rowena151.endoverhaul.first.Wayfinder.target(level, f);
        if (want == null) h.assertTrue(to == null, "led to " + to + " with no well in reach");
        else h.assertTrue(to != null && to.getX() == want.x() && to.getZ() == want.z(), "led to " + to + ", the next well is " + want);
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void newCairnsAndCropsGoOnlyOnTheWellsPlots(GameTestHelper h) {
        ground(h);
        well(h);
        var level = h.getLevel();
        BlockPos heart = h.absolutePos(CENTRE);
        Cairns c = Cairns.get(level);
        c.forget(heart);
        // No plots (the well was never generated here): End Stone all round, yet nothing new is begun or planted.
        c.well(heart).plotted = true;
        h.assertTrue(c.pick(level, heart, FirstRole.GATHERER, level.getRandom()) == null, "a cairn was begun off the well's plots");
        h.assertTrue(c.tend(level, heart, null, level.getRandom()) == null, "a crop was planted off the well's plots");
        BlockPos plot = h.absolutePos(new BlockPos(13, 1, 20));
        c.addPlot(heart, plot);
        var s = c.pick(level, heart, FirstRole.GATHERER, level.getRandom());
        h.assertTrue(s != null && s.base.equals(plot), "the new cairn is at " + (s == null ? null : s.base) + ", not on the plot " + plot);
        // A player's block over the plot: it is skipped from then on.
        c.forget(heart);
        c.addPlot(heart, plot);
        h.setBlock(new BlockPos(13, 1, 20), Blocks.END_STONE);
        h.assertTrue(c.pick(level, heart, FirstRole.GATHERER, level.getRandom()) == null, "a cairn was begun on a player's End Stone");
        c.forget(heart);
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aBlockedStackIsLeftAndNeverStallsTheWell(GameTestHelper h) {
        ground(h);
        well(h);
        var level = h.getLevel();
        BlockPos heart = h.absolutePos(CENTRE);
        Cairns c = Cairns.get(level);
        c.forget(heart);
        c.well(heart).plotted = true;
        BlockPos base = h.absolutePos(new BlockPos(19, 1, 13));
        int target = Cairns.targetHeight(FirstWellSites.CAIRN);
        level.setBlock(base, Cairns.blockFor(FirstWellSites.CAIRN, 0, target, base.getX(), base.getZ()), 3);
        var stack = c.adopt(heart, base, FirstWellSites.CAIRN, target, 1);
        level.setBlock(base.above(), Blocks.SCULK_VEIN.defaultBlockState().setValue(net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(net.minecraft.core.Direction.DOWN), true), 3);
        for (int i = 0; i < EndOverhaulConfig.stackTries(); i++) c.place(level, heart, stack, null);
        h.assertTrue(stack.grown() && stack.built == 1, "the blocked cairn is still waiting (" + stack.built + " of " + stack.target + ")");
        h.assertTrue(c.pick(level, heart, FirstRole.GATHERER, level.getRandom()) == null, "the blocked cairn was picked again");
        h.assertTrue(level.getBlockState(base.above()).is(Blocks.SCULK_VEIN), "the block over it was touched");
        c.forget(heart);
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void harvestingAChorusCropLeavesTheRoofOverIt(GameTestHelper h) {
        ground(h);
        well(h);
        var level = h.getLevel();
        BlockPos heart = h.absolutePos(CENTRE);
        Cairns c = Cairns.get(level);
        c.forget(heart);
        BlockPos root = h.absolutePos(new BlockPos(13, 1, 19));
        c.well(heart).plotted = true;
        c.well(heart).crops.add(root);
        int tall = EndOverhaulConfig.cropHeight() + 1;
        for (int k = 0; k < tall - 1; k++) level.setBlock(root.above(k), Blocks.CHORUS_PLANT.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChorusPlantBlock.DOWN, true).setValue(net.minecraft.world.level.block.ChorusPlantBlock.UP, true), 2);
        level.setBlock(root.above(tall - 1), Blocks.CHORUS_FLOWER.defaultBlockState(), 2);
        level.setBlock(root.above(tall), Blocks.OAK_PLANKS.defaultBlockState(), 2); // a player's roof right over it
        h.assertTrue(root.equals(c.tend(level, heart, null, level.getRandom())), "the grown crop was not harvested");
        h.assertTrue(level.getBlockState(root.above(tall)).is(Blocks.OAK_PLANKS), "the roof over the crop was broken");
        h.assertTrue(level.getBlockState(root).is(Blocks.CHORUS_FLOWER), "the crop was not planted again");
        c.forget(heart);
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void theFirstHuntOnlyWildBeasts(GameTestHelper h) {
        ground(h);
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(13, 1, 13));
        // Made by hand: the helper's spawn marks a mob persistent, as a player's own would be.
        var wild = io.github.rowena151.endoverhaul.registry.ModGrazers.BREATH_GRAZER.get().create(h.getLevel());
        BlockPos wp = h.absolutePos(new BlockPos(10, 1, 13));
        wild.moveTo(wp.getX() + 0.5, wp.getY(), wp.getZ() + 0.5);
        h.getLevel().addFreshEntity(wild);
        var baby = h.spawn(io.github.rowena151.endoverhaul.registry.ModGrazers.BREATH_GRAZER.get(), new BlockPos(16, 1, 13));
        baby.setAge(-24000);
        var fed = h.spawn(io.github.rowena151.endoverhaul.registry.ModGrazers.BREATH_GRAZER.get(), new BlockPos(13, 1, 10));
        fed.setPersistenceRequired();
        var bucketed = h.spawn(io.github.rowena151.endoverhaul.registry.ModDrifters.VOID_DRIFTER.get(), new BlockPos(13, 1, 16));
        bucketed.setFromBucket(true);
        var saddled = h.spawn(io.github.rowena151.endoverhaul.registry.ModDrifters.VOID_DRIFTER.get(), new BlockPos(10, 1, 10));
        saddled.setChorusSaddled(true);
        if (EndOverhaulConfig.huntBeasts()) h.assertTrue(WellLife.beast(f, wild), "a wild Grazer is not hunted");
        h.assertFalse(WellLife.beast(f, baby), "a baby Grazer is hunted");
        h.assertFalse(WellLife.beast(f, fed), "a player's Grazer is hunted");
        h.assertFalse(WellLife.beast(f, bucketed), "a Drifter from a bucket is hunted");
        h.assertFalse(WellLife.beast(f, saddled), "a saddled Drifter is hunted");
        wild.discard();
        h.succeed();
    }
}

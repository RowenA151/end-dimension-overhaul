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
import io.github.rowena151.endoverhaul.structure.LatticeGatePiece;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The First's wells (V1-G): the well site, building a cairn, a rite, a dead Lattice Gate, and wayfinding to wells. */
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
        // No houses: nothing stands more than four blocks over the well's rim anywhere on the site.
        for (BlockPos p : BlockPos.betweenClosed(h.absolutePos(new BlockPos(0, 6, 0)), h.absolutePos(new BlockPos(26, 13, 26))))
            if (!level.getBlockState(p).isAir()) h.fail("something built tall at " + p + ": " + level.getBlockState(p));
        // The Heart learns its starters as its own cairns.
        Cairns.get(level).seed(level, heart);
        h.assertTrue(Cairns.get(level).stacks(heart).size() == starters.size(), "the Heart took on " + Cairns.get(level).stacks(heart).size() + " of "
                + starters.size() + " starters");
        Cairns.get(level).forget(heart);
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 900)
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

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aLatticeGateIsADeadRuinThatTakesNoOne(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos portal = h.absolutePos(new BlockPos(13, 10, 13));
        var piece = new LatticeGatePiece(portal, level.getSeed(), true);
        h.assertTrue(piece.ruinOnly() && piece.form() == 2, "a new gate is not a ruin");
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), piece.getBoundingBox(),
                new ChunkPos(portal), portal);
        for (BlockPos p : BlockPos.betweenClosed(portal.offset(-3, -1, -3), portal.offset(4, 5, 3)))
            if (level.getBlockState(p).is(ModLattice.LATTICE_PORTAL.get())) h.fail("the dead gate has a portal block at " + p);
        // A portal block set by hand is inert too: no one is carried anywhere.
        BlockPos hand = h.absolutePos(new BlockPos(2, 1, 2));
        level.setBlock(hand, ModLattice.LATTICE_PORTAL.get().defaultBlockState(), 2);
        @SuppressWarnings("removal")
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(hand.getX() + 0.5, hand.getY(), hand.getZ() + 0.5);
        var block = (io.github.rowena151.endoverhaul.block.LatticePortalBlock) ModLattice.LATTICE_PORTAL.get();
        h.assertTrue(block.getPortalDestination(level, p, hand) == null, "the dead portal leads somewhere");
        level.getBlockState(hand).entityInside(level, hand, p);
        h.assertFalse(p.isOnPortalCooldown() || p.portalProcess != null && p.portalProcess.isInsidePortalThisTick(), "standing in the dead portal started a crossing");
        h.succeed();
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
}

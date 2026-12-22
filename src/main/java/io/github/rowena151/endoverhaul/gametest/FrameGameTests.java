package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.ThresholdFrameBlock;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.portal.DimensionTransition;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** M0 #5: positional, two-way End frames, and the 2×2 Threshold frame. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FrameGameTests {
    private FrameGameTests() {}

    @GameTest(template = "empty5")
    public static void thresholdFrameLightsWhenSocketsFilled(GameTestHelper h) {
        BlockPos corner = new BlockPos(1, 1, 1);
        List<BlockPos> ring = ThresholdFrameBlock.ring(corner);
        var frame = ModBlocks.THRESHOLD_FRAME.get().defaultBlockState();
        for (int i = 0; i < ring.size(); i++)
            h.setBlock(ring.get(i), frame.setValue(ThresholdFrameBlock.SOCKET, i % 2 == 0).setValue(ThresholdFrameBlock.EYE, i == 0 || i == 2));
        // Two of four sockets filled: not lit.
        h.assertFalse(ThresholdFrameBlock.tryLight(h.getLevel(), h.absolutePos(ring.get(0))), "lit with empty sockets");
        h.setBlock(ring.get(4), frame.setValue(ThresholdFrameBlock.SOCKET, true).setValue(ThresholdFrameBlock.EYE, true));
        h.setBlock(ring.get(6), frame.setValue(ThresholdFrameBlock.SOCKET, true).setValue(ThresholdFrameBlock.EYE, true));
        h.assertTrue(ThresholdFrameBlock.tryLight(h.getLevel(), h.absolutePos(ring.get(6))), "did not light with all sockets filled");
        for (BlockPos o : ThresholdFrameBlock.opening(corner)) h.assertBlockPresent(ModBlocks.THRESHOLD_PORTAL.get(), o);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void vanillaPortalIsPositional(GameTestHelper h) {
        ServerLevel ow = h.getLevel();
        ArmorStand stand = h.spawn(EntityType.ARMOR_STAND, new BlockPos(1, 1, 1));
        BlockPos at = stand.blockPosition();
        DimensionTransition t = ((EndPortalBlock) Blocks.END_PORTAL).getPortalDestination(ow, stand, at);
        h.assertTrue(t != null && t.newLevel().dimension() == Level.END, "not sent to the End");
        // Game tests run millions of blocks out, so the vanilla portal path lands clamped to the border; check the
        // scaling itself at a normal position.
        ServerLevel end = t.newLevel();
        var in = io.github.rowena151.endoverhaul.travel.PositionalTravel.to(ow, end, stand, new net.minecraft.world.phys.Vec3(1000.5, 70, -1000.5), 1.0).orElseThrow();
        h.assertTrue(Math.abs(in.pos().x - 8004) <= 66 && Math.abs(in.pos().z + 8004) <= 66, "landed at " + in.pos() + ", expected near 8004,-8004");
        var out = io.github.rowena151.endoverhaul.travel.PositionalTravel.to(end, ow, stand, new net.minecraft.world.phys.Vec3(8000.5, 60, 8000.5), 1.0).orElseThrow();
        h.assertTrue(Math.abs(out.pos().x - 1000.5) < 1 && Math.abs(out.pos().z - 1000.5) < 1, "returned to " + out.pos());
        DimensionTransition back = ((EndPortalBlock) Blocks.END_PORTAL).getPortalDestination(end, stand, new BlockPos(8000, 60, 8000));
        h.assertTrue(back != null && back.newLevel().dimension() == Level.OVERWORLD, "return not to the Overworld");
        h.succeed();
    }

    /**
     * Back through an End frame, a player comes out on the paired Overworld frame: a 2x2 Threshold ring with its sockets
     * empty, or a vanilla 3x3 frame with no Eyes. Either way the pair lights (Eyes in, opening filled) and the player
     * stands on one of its frame blocks with room over their head, never in the opening; a covered frame block is skipped.
     */
    @GameTest(template = "empty5")
    public static void goingThroughLightsThePairAndStandsOnIt(GameTestHelper h) {
        ServerLevel ow = h.getLevel();
        ServerLevel end = ow.getServer().getLevel(Level.END);
        var p = h.makeMockServerPlayerInLevel();
        try {
            for (int size : new int[] {2, 3}) {
                for (BlockPos q : BlockPos.betweenClosed(0, 1, 0, 4, 3, 4)) h.setBlock(q, Blocks.AIR);
                io.github.rowena151.endoverhaul.travel.PortalFrame rel = new io.github.rowena151.endoverhaul.travel.PortalFrame(new BlockPos(1, 1, 1), size);
                for (BlockPos r : rel.ring())
                    h.setBlock(r, size == 2 ? ModBlocks.THRESHOLD_FRAME.get().defaultBlockState().setValue(ThresholdFrameBlock.SOCKET, true)
                            : Blocks.END_PORTAL_FRAME.defaultBlockState());
                // the ring block nearest the arrival point is roofed over: the arrival must pick another
                java.util.List<BlockPos> byDistance = new java.util.ArrayList<>(rel.ring());
                byDistance.sort(java.util.Comparator.comparingInt(r -> (r.getX() - 2) * (r.getX() - 2) + (r.getZ() - 2) * (r.getZ() - 2)));
                BlockPos roofed = byDistance.get(0);
                h.setBlock(roofed.above(2), Blocks.STONE);
                BlockPos mid = h.absolutePos(new BlockPos(2, 1, 2));
                p.moveTo(mid.getX() * 8 + 0.5, 60, mid.getZ() * 8 + 0.5);
                DimensionTransition t = io.github.rowena151.endoverhaul.travel.PositionalTravel.frame(end, p, new BlockPos(mid.getX() * 8, 60, mid.getZ() * 8));
                h.assertTrue(t != null && t.newLevel() == ow, size + "x" + size + ": not back to the Overworld");
                BlockPos on = BlockPos.containing(t.pos()).below();
                var abs = new io.github.rowena151.endoverhaul.travel.PortalFrame(h.absolutePos(rel.corner()), size);
                h.assertTrue(abs.ring().contains(on), size + "x" + size + ": landed at " + t.pos() + ", not standing on the frame");
                h.assertFalse(on.equals(h.absolutePos(roofed)), size + "x" + size + ": landed under the roof");
                h.assertTrue(abs.lit(ow), size + "x" + size + ": the pair was not lit");
                for (BlockPos r : abs.ring()) {
                    var st = ow.getBlockState(r);
                    boolean eye = size == 2 ? st.getValue(ThresholdFrameBlock.EYE) : st.getValue(net.minecraft.world.level.block.EndPortalFrameBlock.HAS_EYE);
                    h.assertTrue(eye, size + "x" + size + ": socket " + r + " has no Eye");
                }
                h.assertTrue(io.github.rowena151.endoverhaul.travel.PortalFrame.at(ow, abs.opening().get(0)) != null, "the lit opening is not found as a frame");
                h.setBlock(roofed.above(2), Blocks.AIR);
            }
        } finally {
            ow.getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    /** A pair whose opening someone filled is not lit over their blocks (the chest stays); the arrival still stands on the frame. */
    @GameTest(template = "empty5")
    public static void aFilledOpeningIsNotLitOver(GameTestHelper h) {
        ServerLevel ow = h.getLevel();
        ServerLevel end = ow.getServer().getLevel(Level.END);
        var rel = new io.github.rowena151.endoverhaul.travel.PortalFrame(new BlockPos(1, 1, 1), 3);
        for (BlockPos r : rel.ring()) h.setBlock(r, Blocks.END_PORTAL_FRAME.defaultBlockState());
        h.setBlock(new BlockPos(2, 1, 2), Blocks.CHEST);
        var p = h.makeMockServerPlayerInLevel();
        try {
            BlockPos mid = h.absolutePos(new BlockPos(2, 1, 2));
            p.moveTo(mid.getX() * 8 + 0.5, 60, mid.getZ() * 8 + 0.5);
            DimensionTransition t = io.github.rowena151.endoverhaul.travel.PositionalTravel.frame(end, p, new BlockPos(mid.getX() * 8, 60, mid.getZ() * 8));
            h.assertTrue(t != null && t.newLevel() == ow, "not back to the Overworld");
            h.assertBlockPresent(Blocks.CHEST, new BlockPos(2, 1, 2));
            var abs = new io.github.rowena151.endoverhaul.travel.PortalFrame(h.absolutePos(rel.corner()), 3);
            h.assertFalse(abs.lit(ow), "lit over the chest");
            h.assertTrue(abs.ring().contains(BlockPos.containing(t.pos()).below()), "not standing on the frame: " + t.pos());
        } finally {
            ow.getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    /** The Eyrie portal is a 3x3 End frame built lit, its vanilla frames facing the opening (vanilla's own pattern matches it). */
    @GameTest(template = "empty5")
    public static void theEyriePortalIsALitThreeByThree(GameTestHelper h) {
        io.github.rowena151.endoverhaul.structure.EyriePortal.build((x, y, z, st) -> h.setBlock(new BlockPos(x, y, z), st), 1, 1, 1);
        var f = io.github.rowena151.endoverhaul.travel.PortalFrame.at(h.getLevel(), h.absolutePos(new BlockPos(0, 1, 2)));
        h.assertTrue(f != null && f.size() == 3 && f.lit(h.getLevel()), "no lit 3x3 frame: " + f);
        h.assertTrue(net.minecraft.world.level.block.EndPortalFrameBlock.getOrCreatePortalShape().find(h.getLevel(), h.absolutePos(new BlockPos(0, 1, 1))) != null,
                "vanilla's portal pattern does not match the Eyrie frame");
        h.succeed();
    }

    /** The dragon's death makes no exit portal (Rowen: "the nest is not a portal"): no portal blocks, no egg block. */
    @GameTest(template = "empty5")
    public static void aSlainDragonMakesNoExitPortal(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        h.setBlock(new BlockPos(2, 1, 2), Blocks.END_STONE_BRICKS);
        for (int y = 2; y <= 4; y++) h.setBlock(new BlockPos(2, y, 2), Blocks.BEDROCK);
        var cell = new io.github.rowena151.endoverhaul.lattice.CellPos(90_001, 90_001 + (int) (level.getGameTime() & 0xFF));
        var d = io.github.rowena151.endoverhaul.registry.ModDragon.CLUSTER_DRAGON.get().create(level);
        d.setNoAi(true);
        d.setCell(cell);
        d.setFightOrigin(h.absolutePos(new BlockPos(2, 4, 2)));
        d.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 8, 2.5)));
        level.addFreshEntity(d);
        io.github.rowena151.endoverhaul.dragon.DragonData.get(level.getServer()).setDragon(cell, d.getUUID());
        d.remove(net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        h.assertTrue(io.github.rowena151.endoverhaul.dragon.DragonData.get(level.getServer()).killedBefore(cell), "the kill was not recorded");
        int portals = 0, eggs = 0;
        for (BlockPos q : BlockPos.betweenClosed(h.absolutePos(new BlockPos(-2, 0, -2)), h.absolutePos(new BlockPos(6, 6, 6)))) {
            if (level.getBlockState(q).getBlock() instanceof EndPortalBlock) portals++;
            if (level.getBlockState(q).is(Blocks.DRAGON_EGG)) eggs++;
        }
        h.assertTrue(portals == 0, portals + " exit portal blocks after the kill");
        h.assertTrue(eggs == 0, eggs + " dragon egg blocks after the kill");
        // what the kill dropped, and nothing else: the tests beside this one have dragons of their own
        for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new net.minecraft.world.phys.AABB(h.absolutePos(BlockPos.ZERO)).inflate(8),
                e -> e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof net.minecraft.world.entity.ExperienceOrb))
            e.discard();
        h.succeed();
    }
}

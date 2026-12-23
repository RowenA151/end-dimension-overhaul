package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.air.BlockSpots;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The search behind {@code client/BlockAir}: it finds what is there, forgets what was mined, and tells the kinds apart. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class BlockSpotsGameTests {
    private static final int WHOLE = BlockSpots.SIDE * BlockSpots.SIDE * BlockSpots.SIDE;

    @GameTest(template = "empty5")
    public static void theAirFollowsItsBlocks(GameTestHelper h) {
        // blocks no other test sets down, so a neighbour's are not counted
        BlockSpots spots = new BlockSpots(List.of(s -> s.is(Blocks.LODESTONE), s -> s.is(Blocks.CONDUIT)));
        BlockPos a = new BlockPos(1, 2, 1), b = new BlockPos(3, 2, 3);
        BlockPos eye = h.absolutePos(new BlockPos(2, 2, 2));
        var level = h.getLevel();
        var r = RandomSource.create(5);
        var m = new BlockPos.MutableBlockPos();
        double x = eye.getX() + 0.5, y = eye.getY() + 0.5, z = eye.getZ() + 0.5;
        spots.step(level, eye, WHOLE);
        double before = spots.near(0, x, y, z, 40);
        h.setBlock(a, Blocks.LODESTONE);
        h.setBlock(b, Blocks.LODESTONE);
        spots.step(level, eye, WHOLE);
        double two = spots.near(0, x, y, z, 40) - before;
        h.assertTrue(two > 1.7 && two <= 2, "two blocks near by count as " + two);
        h.assertTrue(spots.near(1, x, y, z, 40) == 0, "it took them for the other kind");
        h.assertTrue(!spots.pick(1, level, r, x, y, z, 6, m), "it picked a block that isn't there");
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        for (int i = 0; i < 64; i++) if (spots.pick(0, level, r, x, y, z, 4, m)) seen.add(m.immutable());
        h.assertTrue(seen.equals(java.util.Set.of(h.absolutePos(a), h.absolutePos(b))), "it picked " + seen);
        for (int x1 = 0; x1 < 5; x1++) for (int z1 = 0; z1 < 5; z1++) h.setBlock(new BlockPos(x1, 4, z1), Blocks.CONDUIT); // more than it keeps of each section
        spots.step(level, eye, WHOLE);
        double many = spots.near(1, x, y, z, 40);
        h.assertTrue(many > 20 && many <= 25, "25 blocks near by count as " + many);
        // the same cells now hold other sections, on the far side of the origin too: nothing of the old ones may show there
        for (BlockPos far : new BlockPos[] {eye.offset(16 * BlockSpots.SIDE, 0, 0), new BlockPos(-40, eye.getY(), -40)}) {
            if (Math.abs(far.getX() - eye.getX()) < 80 && Math.abs(far.getZ() - eye.getZ()) < 80) continue;
            h.assertTrue(spots.near(1, far.getX(), far.getY(), far.getZ(), 40) == 0, "it counts blocks far away before it has looked");
            spots.step(level, far, WHOLE);
            h.assertTrue(spots.near(1, far.getX(), far.getY(), far.getZ(), 40) == 0, "it counts blocks far away");
        }
        spots.step(level, eye, WHOLE);
        h.assertTrue(Math.abs(spots.near(1, x, y, z, 40) - many) < 0.01, "it lost them on the way back");
        spots.clear();
        h.assertTrue(spots.near(1, x, y, z, 40) == 0, "it kept them through a clear");
        spots.step(level, eye, WHOLE);
        h.setBlock(a, Blocks.AIR);
        for (int i = 0; i < 64; i++) h.assertTrue(!spots.pick(0, level, r, x, y, z, 4, m) || m.equals(h.absolutePos(b)), "it picked a block just mined");
        h.setBlock(b, Blocks.AIR);
        for (int i = 0; i < WHOLE; i++) spots.step(level, eye, 1); // a section a tick, as the client goes round
        h.assertTrue(Math.abs(spots.near(0, x, y, z, 40) - before) < 0.01, "it still counts blocks that were mined");
        h.succeed();
    }
}

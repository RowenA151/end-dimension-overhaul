package io.github.rowena151.endoverhaul.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.AABB;

/**
 * Chunk tickets for tests whose entities leave the test's own structure. The game-test runner force-loads only the
 * chunks the structure touches, and a forced chunk ticks entities in itself alone (its neighbours only tick blocks);
 * mock players never update their chunk tickets after they are moved. So an entity that crosses into a chunk outside
 * the structure simply stops ticking there, and one put down in a chunk not loaded as a full chunk is not even found
 * by a search of its area, unless a neighbouring test happens to force that chunk: a test that passes
 * or fails by where it was put on the grid. The runner lets go of every forced chunk when the batch ends.
 */
final class TestChunks {
    private TestChunks() {}

    /** Forces every chunk within {@code margin} blocks (horizontally) of the test's structure. */
    static void force(GameTestHelper h, int margin) {
        AABB b = h.getBounds();
        int x0 = ((int) Math.floor(b.minX) - margin) >> 4, x1 = ((int) Math.floor(b.maxX) + margin) >> 4;
        int z0 = ((int) Math.floor(b.minZ) - margin) >> 4, z1 = ((int) Math.floor(b.maxZ) + margin) >> 4;
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) h.getLevel().setChunkForced(x, z, true);
    }
}

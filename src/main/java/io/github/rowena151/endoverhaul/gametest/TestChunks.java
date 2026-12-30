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
 * <p>
 * A ticket alone is not enough: the chunks load and generate off-thread, and the game-test server sprints its ticks, so
 * a whole test could run out before they were ready (the census put First into a chunk still hidden from searches;
 * a catalyst's sculk stalled at the edge of a chunk that did not tick yet), the more so on a busy CI runner. So
 * {@link #force} waits, on the server thread, until every chunk it forced ticks entities.
 */
final class TestChunks {
    private TestChunks() {}

    /** Forces every chunk within {@code margin} blocks (horizontally) of the test's structure. */
    static void force(GameTestHelper h, int margin) {
        force(h, h.getBounds().inflate(margin, 0, margin));
    }

    /** Forces every chunk of {@code b} (world coordinates): for a long flight one way, the strip it flies over, not a square as wide. */
    static void force(GameTestHelper h, AABB b) {
        int x0 = (int) Math.floor(b.minX) >> 4, x1 = (int) Math.floor(b.maxX) >> 4;
        int z0 = (int) Math.floor(b.minZ) >> 4, z1 = (int) Math.floor(b.maxZ) >> 4;
        force(h, x0, z0, x1, z1);
    }

    /** The same for the chunks from ({@code x0}, {@code z0}) to ({@code x1}, {@code z1}), both included. */
    static void force(GameTestHelper h, int x0, int z0, int x1, int z1) {
        force(h.getLevel(), x0, z0, x1, z1);
    }

    /** The same in a smoke check, which lets go of them itself (setChunkForced false). */
    static void force(net.minecraft.server.level.ServerLevel level, int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) level.setChunkForced(x, z, true);
        var chunks = level.getChunkSource();
        long deadline = System.nanoTime() + 30_000_000_000L; // a backstop only: a chunk that never comes fails its test as before
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                net.minecraft.core.BlockPos at = new net.minecraft.world.level.ChunkPos(x, z).getWorldPosition();
                // pollTask runs the ticket updates, then the main-thread chunk tasks (promotions, entity-section status).
                while (!level.isPositionEntityTicking(at) && System.nanoTime() < deadline)
                    if (!chunks.pollTask()) java.util.concurrent.locks.LockSupport.parkNanos(100_000L);
            }
    }
}

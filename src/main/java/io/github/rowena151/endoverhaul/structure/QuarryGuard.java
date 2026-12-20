package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.QuarryConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/**
 * The Peeled hold the First's quarries (w4 ticket C): whether End (x, z) lies within {@code quarry.peeledRange} of a
 * quarry, for {@link io.github.rowena151.endoverhaul.peeled.PeeledSpawner}. Reads only loaded chunks' structure
 * references (never loads or generates one). Server thread, at spawn time.
 */
public final class QuarryGuard {
    private QuarryGuard() {}

    public static boolean near(ServerLevel level, int x, int z) {
        int range = QuarryConfig.peeledRange();
        if (range <= 0 || QuarryConfig.peeledFactor() == 1.0) return false;
        var quarry = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(ObsidianQuarryStructure.KEY);
        if (quarry == null) return false;
        var sm = level.structureManager();
        // A start's references reach only the chunks its pieces touch: look in the chunks round (x, z) as far as the range.
        for (int cx = (x - range) >> 4; cx <= (x + range) >> 4; cx++)
            for (int cz = (z - range) >> 4; cz <= (z + range) >> 4; cz++) {
                var chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null || chunk.getReferencesForStructure(quarry).isEmpty()) continue;
                for (var start : sm.startsForStructure(new ChunkPos(cx, cz), s -> s == quarry)) {
                    var b = start.getBoundingBox();
                    if (x >= b.minX() - range && x <= b.maxX() + range && z >= b.minZ() - range && z <= b.maxZ() + range) return true;
                }
            }
        return false;
    }
}

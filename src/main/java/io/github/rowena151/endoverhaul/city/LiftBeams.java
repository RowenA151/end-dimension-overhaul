package io.github.rowena151.endoverhaul.city;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Keeps what grows out of a city's own rooms ({@link CityRoomPiece}: a Parasol's fronds once closed a gallery's steps on seed 1)
 * and out of the beams of its gravity lifts ({@link CityLiftPiece}): a Parasol's limbs once closed one
 * on seed 4, and a Shelf Crystal leaned into another, so a rider stuck halfway up; an islet
 * hung in a ship's on seed 20261214. The city is laid out before anything
 * grows, so growth asks here and roots elsewhere. Thread safe: reads the region's structure starts only.
 */
public final class LiftBeams {
    private LiftBeams() {}

    /** The boxes of every lift beam (and a jetty's own) and every room of the city's own in chunk (cx, cz) or those round it: all that growth reaching up to 16 blocks out of the chunk's columns can meet. */
    public static List<BoundingBox> near(WorldGenLevel level, int cx, int cz) {
        List<BoundingBox> out = new java.util.ArrayList<>(0);
        Set<StructureStart> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                if (!level.hasChunk(cx + i, cz + j)) continue;
                for (var e : level.getChunk(cx + i, cz + j).getAllReferences().entrySet())
                    for (long ref : e.getValue()) {
                        int x = ChunkPos.getX(ref), z = ChunkPos.getZ(ref);
                        if (!level.hasChunk(x, z)) continue;
                        StructureStart start = level.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(e.getKey());
                        if (start == null || !start.isValid() || !seen.add(start)) continue;
                        for (var piece : start.getPieces())
                            if (piece instanceof CityLiftPiece lift) {
                                out.add(lift.beam());
                                out.add(lift.getBoundingBox());
                            } else if (piece instanceof CityRoomPiece) out.add(piece.getBoundingBox());
                    }
            }
        return out;
    }

    /** Whether growth rooted at (x, y, z), reaching {@code reach} blocks to every side and {@code height} up, could meet one of {@code beams}. */
    public static boolean meets(List<BoundingBox> beams, int x, int y, int z, int reach, int height) {
        for (BoundingBox b : beams)
            if (x + reach >= b.minX() && x - reach <= b.maxX() && z + reach >= b.minZ() && z - reach <= b.maxZ() && y <= b.maxY() && y + height >= b.minY()) return true;
        return false;
    }
}

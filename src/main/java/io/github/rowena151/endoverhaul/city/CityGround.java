package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.worldgen.StructureSpots;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * The ground an End City really covers, for a structure that must stay out of it. A set's exclusion zone only keeps off
 * the chunk a city starts in, whether or not one stands there, while its towers and bridges reach many chunks further.
 */
public final class CityGround {
    private CityGround() {}

    /** Chunks from its start chunk to look for a city: its furthest pieces lie about 163 blocks out (406 cities laid out), plus the asker's own half width. */
    private static final int REACH = 12;

    /**
     * Whether a piece of a nearby End City meets {@code box}. Lays those cities out from the seed as the world will, without
     * a chunk (thread safe), so ask it last. Never ask it while a city is being laid out.
     */
    public static boolean meets(Structure.GenerationContext ctx, BoundingBox box) {
        var set = ctx.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(BuiltinStructureSets.END_CITIES);
        if (set == null) return false;
        ChunkPos here = new ChunkPos(box.getCenter());
        for (int[] at : StructureSpots.endCitiesNear(ctx.seed(), here.x, here.z, REACH))
            for (var entry : set.structures()) {
                Structure city = entry.structure().value();
                StructureStart start = city.generate(ctx.registryAccess(), ctx.chunkGenerator(), ctx.biomeSource(), ctx.randomState(), ctx.structureTemplateManager(),
                        ctx.seed(), new ChunkPos(at[0], at[1]), 0, ctx.heightAccessor(), city.biomes()::contains);
                if (start.isValid() && start.getPieces().stream().anyMatch(p -> p.getBoundingBox().intersects(box))) return true;
            }
        return false;
    }
}

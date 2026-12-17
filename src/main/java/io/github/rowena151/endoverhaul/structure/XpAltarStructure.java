package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModRift;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * The XP Altar: a rare ruined shrine on the Overworld surface, ringed with the sculk it burns to repair Rift Gates.
 * The site's floor sits at the median ground height under it, so on a slope it cuts into the high side and stands
 * on footings on the low side; sites on cliffs or in water are skipped.
 */
public class XpAltarStructure extends Structure {
    public static final MapCodec<XpAltarStructure> CODEC = simpleCodec(XpAltarStructure::new);
    /** Ground rise across the site past which no altar is placed. */
    private static final int STEEPEST = 12;

    public XpAltarStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        var gen = ctx.chunkGenerator();
        int sea = gen.getSeaLevel();
        int[] h = new int[9];
        int wet = 0;
        for (int i = 0; i < 9; i++) {
            int sx = x, sz = z;
            if (i > 0) {
                double a = (i - 1) * Math.PI / 4;
                sx += (int) Math.round(Math.cos(a) * 6);
                sz += (int) Math.round(Math.sin(a) * 6);
            }
            int floor = gen.getFirstOccupiedHeight(sx, sz, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
            int top = gen.getFirstOccupiedHeight(sx, sz, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            if (top > floor || floor <= sea) {
                if (i == 0) return Optional.empty(); // not in water
                wet++;
            }
            h[i] = floor;
        }
        if (wet > 2) return Optional.empty();
        int[] sorted = h.clone();
        Arrays.sort(sorted);
        if (sorted[8] - sorted[0] > STEEPEST) return Optional.empty();
        // The floor's top face is the median ground; the piece's origin is where one stands on it.
        BlockPos center = new BlockPos(x, Math.max(sorted[4], sea) + 1, z);
        long seed = ctx.seed();
        int pick = ctx.random().nextInt(XpAltarPiece.VARIANTS * 4);
        return Optional.of(new GenerationStub(center, b -> b.addPiece(new XpAltarPiece(center, seed, pick % XpAltarPiece.VARIANTS, pick / XpAltarPiece.VARIANTS))));
    }

    @Override
    public StructureType<?> type() {
        return ModRift.XP_ALTAR_STRUCTURE.get();
    }
}

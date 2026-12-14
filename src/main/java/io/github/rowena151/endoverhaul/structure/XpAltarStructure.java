package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModRift;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** The XP Altar: a rare small shrine on the Overworld surface, ringed with the sculk it burns to repair Rift Gates. */
public class XpAltarStructure extends Structure {
    public static final MapCodec<XpAltarStructure> CODEC = simpleCodec(XpAltarStructure::new);

    public XpAltarStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        int y = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        if (y <= ctx.chunkGenerator().getSeaLevel()) return Optional.empty(); // not in water
        BlockPos center = new BlockPos(x, y, z);
        long seed = ctx.seed();
        return Optional.of(new GenerationStub(center, b -> b.addPiece(new XpAltarPiece(center, seed))));
    }

    @Override
    public StructureType<?> type() {
        return ModRift.XP_ALTAR_STRUCTURE.get();
    }
}

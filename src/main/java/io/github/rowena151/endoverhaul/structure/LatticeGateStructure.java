package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** A Lattice Gate: a small island in the Wastes carrying the ruin of a portal to the Lattice (docs/07; dead since 1.0.0). */
public class LatticeGateStructure extends Structure {
    public static final MapCodec<LatticeGateStructure> CODEC = simpleCodec(LatticeGateStructure::new);

    public LatticeGateStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        return EndLattice.gates(ctx.seed()).gateInChunk(ctx.chunkPos().x, ctx.chunkPos().z).map(g -> {
            BlockPos at = new BlockPos(g.x(), EndOverhaulConfig.latticeFloorY(), g.z());
            boolean spansX = io.github.rowena151.endoverhaul.lattice.LatticeGates.spansX(g);
            long seed = ctx.seed();
            // A dead gate (1.0.0): a ruin, no portal and no village; the First live by their wells now.
            return new GenerationStub(at, b -> b.addPiece(new LatticeGatePiece(at, seed, spansX)));
        });
    }

    @Override
    public StructureType<?> type() {
        return ModLattice.GATE_STRUCTURE.get();
    }
}

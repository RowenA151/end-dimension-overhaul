package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** A Lattice Gate: a small island in the Wastes carrying a fixed portal to the Lattice (docs/07). */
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
            boolean village = EndOverhaulConfig.gateVillages();
            return new GenerationStub(at, b -> {
                b.addPiece(new LatticeGatePiece(at, seed, spansX, village));
                if (!village) return;
                // A First village on the gate's island (Rowen: Lattice Gates inside First villages). Every side of its
                // well has room for a role's place except the one facing back to the gate.
                BlockPos centre = LatticeGatePiece.villageCentre(at, spansX);
                int[] sites = {1, 1, 1, 1};
                sites[spansX ? 2 : 3] = FirstVillagePiece.NO_SITE; // west or north: toward the portal
                // Its Wayfinder stone points on to the next gate.
                int gateDir = -1;
                var next = EndLattice.gates(seed).near(centre.getX(), centre.getZ(), EndOverhaulConfig.wayfinderRange()).stream()
                        .filter(o -> o.x() != g.x() || o.z() != g.z()).findFirst();
                if (next.isPresent()) {
                    int dx = next.get().x() - centre.getX(), dz = next.get().z() - centre.getZ();
                    gateDir = (Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? net.minecraft.core.Direction.EAST : net.minecraft.core.Direction.WEST)
                            : (dz > 0 ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.NORTH)).get2DDataValue();
                }
                b.addPiece(new FirstVillagePiece(centre, seed, sites, gateDir));
            });
        });
    }

    @Override
    public StructureType<?> type() {
        return ModLattice.GATE_STRUCTURE.get();
    }
}

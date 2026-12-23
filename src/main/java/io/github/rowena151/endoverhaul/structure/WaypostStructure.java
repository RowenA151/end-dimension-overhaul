package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.WaypostConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModWayposts;
import io.github.rowena151.endoverhaul.worldgen.WaypostSites;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * A Waypost (Ribbons landmark, change plan Dec 21). Its site is seed maths ({@link WaypostSites}); the placement
 * ({@link io.github.rowena151.endoverhaul.worldgen.WaypostPlacement}) names the chunk the tower stands in, so the start
 * only builds the piece there. Thread safe: reads only the immutable lattice, the seed and startup config.
 */
public class WaypostStructure extends Structure {
    public static final MapCodec<WaypostStructure> CODEC = simpleCodec(WaypostStructure::new);
    public static final ResourceKey<Structure> KEY = ResourceKey.create(Registries.STRUCTURE, EndOverhaul.id("waypost"));

    public WaypostStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        if (!WaypostConfig.enabled()) return Optional.empty();
        long seed = ctx.seed();
        var lattice = EndLattice.forSeed(seed);
        Optional<WaypostSites.Site> s = WaypostSites.inChunk(lattice, ctx.chunkPos().x, ctx.chunkPos().z);
        if (s.isEmpty()) return Optional.empty();
        WaypostSites.Site site = s.get();
        int lift = WaypostConfig.lanternLift();
        return Optional.of(new GenerationStub(new BlockPos(site.x(), site.floor(), site.z()), b -> b.addPiece(WaypostPiece.of(site, seed, lift, lattice))));
    }

    @Override
    public StructureType<?> type() {
        return ModWayposts.WAYPOST_STRUCTURE.get();
    }
}

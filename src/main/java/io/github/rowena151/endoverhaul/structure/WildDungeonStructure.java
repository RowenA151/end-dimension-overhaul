package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.worldgen.WildDungeonSites;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * A free-standing trial dungeon (gallery finding 5, Dec 21): halls under a court ({@link TrialHallsPlan}), or an open arena. Its site is seed maths ({@link WildDungeonSites}); the
 * placement names the chunk its middle stands in, so the start only plans the island there ({@link DungeonIslandPlan}).
 * Thread safe: reads only the immutable lattice, the seed, startup config and the generator's noise.
 */
public class WildDungeonStructure extends Structure {
    public static final MapCodec<WildDungeonStructure> CODEC = simpleCodec(WildDungeonStructure::new);
    public static final ResourceKey<Structure> KEY = ResourceKey.create(Registries.STRUCTURE, EndOverhaul.id("wild_dungeon"));

    public WildDungeonStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        if (!DungeonConfig.wildEnabled()) return Optional.empty();
        long seed = ctx.seed();
        return WildDungeonSites.inChunk(EndLattice.forSeed(seed), ctx.chunkPos().x, ctx.chunkPos().z)
                .map(s -> new GenerationStub(new BlockPos(s.x(), 64, s.z()), b -> DungeonIslandPlan.wild(ctx, s, seed).forEach(b::addPiece)));
    }

    @Override
    public StructureType<?> type() {
        return ModDungeons.WILD_DUNGEON.get();
    }
}

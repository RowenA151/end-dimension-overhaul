package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** The End's biomes by distance from the domains (docs/11): see {@link EndZones}. Thread safe; reads the immutable lattice. */
public class ClusterBiomeSource extends BiomeSource {
    public static final MapCodec<ClusterBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.CODEC.fieldOf("grove").forGetter(s -> s.grove),
            Biome.CODEC.fieldOf("margin").forGetter(s -> s.margin),
            Biome.CODEC.fieldOf("wastes").forGetter(s -> s.wastes),
            Biome.CODEC.fieldOf("deep").forGetter(s -> s.deep),
            Biome.CODEC.optionalFieldOf("shelf").forGetter(s -> java.util.Optional.of(s.shelf))).apply(i, ClusterBiomeSource::new));

    private final Holder<Biome> grove, margin, wastes, deep, shelf;

    public ClusterBiomeSource(Holder<Biome> grove, Holder<Biome> margin, Holder<Biome> wastes, Holder<Biome> deep, java.util.Optional<Holder<Biome>> shelf) {
        this.grove = grove;
        this.margin = margin;
        this.wastes = wastes;
        this.deep = deep;
        this.shelf = shelf.orElse(wastes); // a data pack without a Shelf keeps End Wastes there
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(grove, margin, wastes, shelf, deep).distinct();
    }

    /** The zone depends only on the column: each worker thread remembers its last one (a chunk asks ~1000 times). */
    private static final class Last {
        Object lattice;
        int qx, qz;
        EndZones.Zone zone;
    }

    private static final ThreadLocal<Last> LAST = ThreadLocal.withInitial(Last::new);

    @Override
    public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
        if (!EndLattice.hasActive()) return wastes;
        var lattice = EndLattice.active();
        Last last = LAST.get();
        if (last.lattice != lattice || last.qx != qx || last.qz != qz) {
            last.zone = EndZones.zone(lattice, (qx << 2) + 2, (qz << 2) + 2, EndOverhaulConfig.biomeMargin(), EndOverhaulConfig.biomeDeep(),
                    EndOverhaulConfig.shelfStart());
            last.lattice = lattice;
            last.qx = qx;
            last.qz = qz;
        }
        return switch (last.zone) {
            case GROVE -> grove;
            case MARGIN -> margin;
            case WASTES -> wastes;
            case SHELF -> shelf;
            case DEEP -> deep;
        };
    }
}

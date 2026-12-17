package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** The End's biomes by seeded noise and rules (docs/11, V1-D): see {@link EndZones} and {@link EndBiomes} (cached per chunk-sized block of quart columns, {@link EndBiomes#quartZone}). Thread safe; reads the immutable lattice and the seed, never live state. */
public class ClusterBiomeSource extends BiomeSource {
    public static final MapCodec<ClusterBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.CODEC.fieldOf("grove").forGetter(s -> s.grove),
            Biome.CODEC.fieldOf("margin").forGetter(s -> s.margin),
            Biome.CODEC.fieldOf("wastes").forGetter(s -> s.wastes),
            Biome.CODEC.fieldOf("deep").forGetter(s -> s.deep),
            Biome.CODEC.optionalFieldOf("shelf").forGetter(s -> java.util.Optional.of(s.shelf)),
            Biome.CODEC.optionalFieldOf("ribbon").forGetter(s -> java.util.Optional.of(s.ribbon))).apply(i, ClusterBiomeSource::new));

    private final Holder<Biome> grove, margin, wastes, deep, shelf, ribbon;

    public ClusterBiomeSource(Holder<Biome> grove, Holder<Biome> margin, Holder<Biome> wastes, Holder<Biome> deep, java.util.Optional<Holder<Biome>> shelf,
            java.util.Optional<Holder<Biome>> ribbon) {
        this.grove = grove;
        this.margin = margin;
        this.wastes = wastes;
        this.deep = deep;
        this.shelf = shelf.orElse(wastes); // a data pack without a Shelf keeps End Wastes there
        this.ribbon = ribbon.orElse(wastes); // likewise without a Ribbon biome (V1-J)
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(grove, margin, wastes, shelf, deep, ribbon).distinct();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
        if (!EndLattice.hasActive()) return wastes;
        EndZones.Zone zone = EndBiomes.quartZone(EndLattice.active(), qx, qz);
        return switch (zone) {
            case GROVE -> grove;
            case MARGIN -> margin;
            case WASTES -> wastes;
            case SHELF -> shelf;
            case DEEP -> deep;
            case RIBBON -> ribbon;
        };
    }
}

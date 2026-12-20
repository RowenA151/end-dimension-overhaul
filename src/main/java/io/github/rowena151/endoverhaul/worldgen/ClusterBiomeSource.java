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
            Biome.CODEC.optionalFieldOf("ribbon").forGetter(s -> java.util.Optional.of(s.ribbon)),
            Biome.CODEC.optionalFieldOf("obsidian").forGetter(s -> java.util.Optional.of(s.obsidian)),
            Biome.CODEC.optionalFieldOf("mushroom").forGetter(s -> java.util.Optional.of(s.mushroom)),
            Biome.CODEC.optionalFieldOf("inverted").forGetter(s -> java.util.Optional.ofNullable(s.inverted)),
            Biome.CODEC.optionalFieldOf("fen").forGetter(s -> java.util.Optional.ofNullable(s.fen))).apply(i, ClusterBiomeSource::new));

    private final Holder<Biome> grove, margin, wastes, deep, shelf, ribbon;
    /** V1-I's patches over the Wastes; a data pack without them keeps End Wastes there. */
    private final Holder<Biome> obsidian, mushroom;
    /** The Inverted Shelf (1.0.0); a data pack without it keeps whatever the rules give under it (End Wastes, Shelf, Kelp Forest). */
    private final Holder<Biome> inverted;
    /** The Breath Fen (docs/20); a data pack without it keeps whatever the rules give under it. */
    private final Holder<Biome> fen;

    public ClusterBiomeSource(Holder<Biome> grove, Holder<Biome> margin, Holder<Biome> wastes, Holder<Biome> deep, java.util.Optional<Holder<Biome>> shelf,
            java.util.Optional<Holder<Biome>> ribbon, java.util.Optional<Holder<Biome>> obsidian, java.util.Optional<Holder<Biome>> mushroom) {
        this(grove, margin, wastes, deep, shelf, ribbon, obsidian, mushroom, java.util.Optional.empty());
    }

    public ClusterBiomeSource(Holder<Biome> grove, Holder<Biome> margin, Holder<Biome> wastes, Holder<Biome> deep, java.util.Optional<Holder<Biome>> shelf,
            java.util.Optional<Holder<Biome>> ribbon, java.util.Optional<Holder<Biome>> obsidian, java.util.Optional<Holder<Biome>> mushroom,
            java.util.Optional<Holder<Biome>> inverted) {
        this(grove, margin, wastes, deep, shelf, ribbon, obsidian, mushroom, inverted, java.util.Optional.empty());
    }

    public ClusterBiomeSource(Holder<Biome> grove, Holder<Biome> margin, Holder<Biome> wastes, Holder<Biome> deep, java.util.Optional<Holder<Biome>> shelf,
            java.util.Optional<Holder<Biome>> ribbon, java.util.Optional<Holder<Biome>> obsidian, java.util.Optional<Holder<Biome>> mushroom,
            java.util.Optional<Holder<Biome>> inverted, java.util.Optional<Holder<Biome>> fen) {
        this.grove = grove;
        this.margin = margin;
        this.wastes = wastes;
        this.deep = deep;
        this.shelf = shelf.orElse(wastes); // a data pack without a Shelf keeps End Wastes there
        this.ribbon = ribbon.orElse(wastes); // likewise without a Ribbon biome (V1-J)
        this.obsidian = obsidian.orElse(wastes);
        this.mushroom = mushroom.orElse(wastes);
        this.inverted = inverted.orElse(null);
        this.fen = fen.orElse(null);
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    /** Whether this source places either V1-I patch biome (a data pack may leave them out: End Wastes stands there then). */
    public boolean hasPatchBiomes() {
        return obsidian != wastes || mushroom != wastes;
    }

    /** Whether this source places the Inverted Shelf (1.0.0): without it the rules never make one (EndBiomes.setInvertedShelf). */
    public boolean hasInvertedShelf() {
        return inverted != null;
    }

    /** Whether this source places the Breath Fen (docs/20): without it the rules never make one (EndBiomes.setFen). */
    public boolean hasFen() {
        return fen != null;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(grove, margin, wastes, shelf, deep, ribbon, obsidian, mushroom, inverted == null ? wastes : inverted, fen == null ? wastes : fen).distinct();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
        var lattice = EndLattice.activeOrNull();
        if (lattice == null) return wastes;
        EndZones.Zone zone = EndBiomes.quartZone(lattice, qx, qz);
        return switch (zone) {
            case GROVE -> grove;
            case MARGIN -> margin;
            case WASTES -> wastes;
            case SHELF -> shelf;
            case DEEP -> deep;
            case RIBBON -> ribbon;
            case OBSIDIAN -> obsidian;
            case MUSHROOM -> mushroom;
            case INVERTED -> inverted == null ? wastes : inverted; // never asked when absent: the rules then make none
            case FEN -> fen == null ? wastes : fen; // likewise
        };
    }
}

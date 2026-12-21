package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lattice.VerticalBiomeRule;
import io.github.rowena151.endoverhaul.lattice.VerticalBiomeRules;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/**
 * The End's biomes by seeded noise and rules (docs/11, V1-D): see {@link EndZones} and {@link EndBiomes} (cached per chunk-sized block of quart columns, {@link EndBiomes#quartZone}). Thread safe; reads the immutable lattice and the seed, never live state.
 * Biomes chosen by height (cave biomes, the deep layer) come first where a {@link VerticalBiomeRule} claims the quart (docs/21).
 */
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
            Biome.CODEC.optionalFieldOf("fen").forGetter(s -> java.util.Optional.ofNullable(s.fen)),
            Vertical.CODEC.listOf().optionalFieldOf("vertical", java.util.List.of()).forGetter(s -> s.verticalList)).apply(i, ClusterBiomeSource::new));

    /**
     * One biome chosen by height (docs/21): the {@link VerticalBiomeRule} registered under {@code rule} decides where,
     * this biome is what stands there. The dimension JSON lists them under {@code "vertical"}; a rule no code registered
     * is never asked, and a registered rule no entry names changes nothing.
     */
    public record Vertical(String rule, Holder<Biome> biome) {
        public static final com.mojang.serialization.Codec<Vertical> CODEC = RecordCodecBuilder.create(i -> i.group(
                com.mojang.serialization.Codec.STRING.fieldOf("rule").forGetter(Vertical::rule),
                Biome.CODEC.fieldOf("biome").forGetter(Vertical::biome)).apply(i, Vertical::new));
    }

    private final Holder<Biome> grove, margin, wastes, deep, shelf, ribbon;
    /** V1-I's patches over the Wastes; a data pack without them keeps End Wastes there. */
    private final Holder<Biome> obsidian, mushroom;
    /** The Inverted Shelf (1.0.0); a data pack without it keeps whatever the rules give under it (End Wastes, Shelf, Kelp Forest). */
    private final Holder<Biome> inverted;
    /** The Breath Fen (docs/20); a data pack without it keeps whatever the rules give under it. */
    private final Holder<Biome> fen;
    /** The biomes chosen by height (docs/21), by rule id; empty keeps the source 2D. */
    private final java.util.List<Vertical> verticalList;
    private final java.util.Map<String, Holder<Biome>> vertical;
    /** The rule ids in the JSON's order (first listed wins a quart two would claim). */
    private final java.util.List<String> verticalOrder;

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
        this(grove, margin, wastes, deep, shelf, ribbon, obsidian, mushroom, inverted, fen, java.util.List.of());
    }

    public ClusterBiomeSource(Holder<Biome> grove, Holder<Biome> margin, Holder<Biome> wastes, Holder<Biome> deep, java.util.Optional<Holder<Biome>> shelf,
            java.util.Optional<Holder<Biome>> ribbon, java.util.Optional<Holder<Biome>> obsidian, java.util.Optional<Holder<Biome>> mushroom,
            java.util.Optional<Holder<Biome>> inverted, java.util.Optional<Holder<Biome>> fen, java.util.List<Vertical> vertical) {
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
        this.verticalList = java.util.List.copyOf(vertical);
        var byRule = new java.util.HashMap<String, Holder<Biome>>();
        for (Vertical v : vertical) byRule.put(v.rule(), v.biome()); // a repeated rule: the last entry wins
        this.vertical = java.util.Map.copyOf(byRule);
        this.verticalOrder = vertical.stream().map(Vertical::rule).distinct().toList();
    }

    /** The biomes this source chooses by height, by rule id (docs/21). */
    public java.util.Map<String, Holder<Biome>> verticalBiomes() {
        return vertical;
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
        return inverted != null || vertical.containsKey(InvertedShelfRule.ID);
    }

    /** Whether this source places the Breath Fen (docs/20): without it the rules never make one (EndBiomes.setFen). */
    public boolean hasFen() {
        return fen != null;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(Stream.of(grove, margin, wastes, shelf, deep, ribbon, obsidian, mushroom, inverted == null ? wastes : inverted, fen == null ? wastes : fen),
                verticalList.stream().map(Vertical::biome)).distinct();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
        var lattice = EndLattice.activeOrNull();
        if (lattice == null) return wastes;
        EndZones.Zone zone = EndBiomes.quartZone(lattice, qx, qz);
        // A biome chosen by height (a cave biome, the deep layer) wins inside its band; the quart's centre decides.
        if (!vertical.isEmpty()) {
            // Asked in the JSON's "vertical" order: the first listed rule that claims the quart wins.
            String rule = VerticalBiomeRules.GLOBAL.pickInOrder(lattice, zone, (qx << 2) + 2, (qy << 2) + 2, (qz << 2) + 2, verticalOrder);
            if (rule != null) return vertical.get(rule);
        }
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

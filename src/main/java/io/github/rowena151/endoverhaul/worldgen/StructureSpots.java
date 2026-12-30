package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.mixin.StructurePlacementInvoker;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement.FrequencyReductionMethod;

/**
 * Where this world's structure sets put the End Cities, Ender Relays, Keeper dungeons and quarries, for the terrain and
 * biome rules, which are worked out from the seed before any structure exists. Read from the loaded structure sets when
 * the server starts, because a mod (Sparse Structures changes every set's spacing and salt) or a data pack may have
 * moved them; the defaults are the sets' own JSON. Immutable once read: thread safe (C2ME).
 */
public final class StructureSpots {
    private StructureSpots() {}

    /** A random spread: one potential start chunk in each square of {@code spacing} chunks, kept with chance {@code frequency}. */
    public record Spread(int spacing, int separation, int salt, RandomSpreadType type, float frequency, FrequencyReductionMethod reduction) {
        Spread(int spacing, int separation, int salt, RandomSpreadType type) {
            this(spacing, separation, salt, type, 1, FrequencyReductionMethod.DEFAULT);
        }

        /** The start chunk {x, z} of square (i, j), as RandomSpreadStructurePlacement works it out; null when its frequency drops it. */
        public int[] start(WorldgenRandom r, long seed, int i, int j) {
            r.setLargeFeatureWithSalt(seed, i, j, salt);
            int span = spacing - separation;
            int x = i * spacing + type.evaluate(r, span), z = j * spacing + type.evaluate(r, span);
            return frequency < 1 && !reduction.shouldGenerate(seed, salt, x, z, frequency) ? null : new int[] {x, z};
        }

        /** Whether a start chunk lies within {@code chunks} of chunk (cx, cz) on both axes, as a set's exclusion zone asks. */
        public boolean near(long seed, int cx, int cz, int chunks) {
            return !within(seed, cx, cz, chunks).isEmpty();
        }

        /** The start chunks {x, z} within {@code chunks} of chunk (cx, cz) on both axes. */
        public List<int[]> within(long seed, int cx, int cz, int chunks) {
            List<int[]> out = new ArrayList<>();
            WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0L));
            for (int i = Math.floorDiv(cx - chunks, spacing); i <= Math.floorDiv(cx + chunks, spacing); i++)
                for (int j = Math.floorDiv(cz - chunks, spacing); j <= Math.floorDiv(cz + chunks, spacing); j++) {
                    int[] at = start(r, seed, i, j);
                    if (at != null && Math.abs(at[0] - cx) <= chunks && Math.abs(at[1] - cz) <= chunks) out.add(at);
                }
            return out;
        }
    }

    /** The four sets' spots. {@code cities} and {@code relays} are null when their set is missing or no random spread; {@code both} holds those that place something. */
    private record Spots(Spread cities, Spread relays, Spread[] both, int keeperSalt, int quarrySalt) {
        Spots(Spread cities, Spread relays, int keeperSalt, int quarrySalt) {
            this(cities, relays, new Spread[] {cities, relays}, keeperSalt, quarrySalt);
        }
    }

    private static final ResourceLocation CITIES = ResourceLocation.withDefaultNamespace("end_cities");
    private static final Spots DEFAULT = new Spots(new Spread(28, 15, 10387313, RandomSpreadType.TRIANGULAR),
            new Spread(28, 11, 52817361, RandomSpreadType.LINEAR), 61803399, 74125963);

    private static volatile Spots spots = DEFAULT;

    /** Reads the sets of the world about to start. Call before any of its chunks or biomes are asked for, then {@link WorldGenCaches#clear}. */
    public static void read(RegistryAccess access) {
        var sets = access.registryOrThrow(Registries.STRUCTURE_SET);
        StructureSet cities = sets.get(CITIES), relays = sets.get(id("ender_relay"));
        Spread c = spread(cities, CITIES), r = spread(relays, id("ender_relay"));
        // A set with nothing in it still keeps others off through their exclusion zones (vanilla asks only its placement), but needs no ground.
        spots = new Spots(c, r, Stream.of(empty(cities) ? null : c, empty(relays) ? null : r).filter(Objects::nonNull).toArray(Spread[]::new),
                salt(sets.get(id("keeper_dungeon")), DEFAULT.keeperSalt), salt(sets.get(id("obsidian_quarry")), DEFAULT.quarrySalt));
    }

    /** Back to the sets' own numbers (when the server has stopped). */
    public static void reset() {
        spots = DEFAULT;
    }

    private static boolean empty(StructureSet set) {
        return set == null || set.structures().isEmpty();
    }

    private static ResourceLocation id(String path) {
        return EndOverhaul.id(path);
    }

    private static Spread spread(StructureSet set, ResourceLocation id) {
        if (set == null) return null;
        if (!(set.placement() instanceof RandomSpreadStructurePlacement p)) {
            EndOverhaul.LOGGER.warn("Structure set {} is not placed by a random spread ({}): the End's land can't keep clear of it", id, set.placement());
            return null;
        }
        var in = (StructurePlacementInvoker) p;
        return new Spread(p.spacing(), p.separation(), in.endoverhaul$salt(), p.spreadType(), in.endoverhaul$frequency(), in.endoverhaul$reduction());
    }

    private static int salt(StructureSet set, int dflt) {
        return set == null ? dflt : ((StructurePlacementInvoker) set.placement()).endoverhaul$salt();
    }

    /** Whether an End City placement chunk lies within {@code chunks} of chunk (cx, cz). */
    public static boolean nearEndCity(long seed, int cx, int cz, int chunks) {
        Spread s = spots.cities;
        return s != null && s.near(seed, cx, cz, chunks);
    }

    /** The End City placement chunks {x, z} within {@code chunks} of chunk (cx, cz); a city need not stand in each. */
    public static List<int[]> endCitiesNear(long seed, int cx, int cz, int chunks) {
        Spread s = spots.cities;
        return s == null ? List.of() : s.within(seed, cx, cz, chunks);
    }

    /** Whether an Ender Relay placement chunk lies within {@code chunks} of chunk (cx, cz). */
    public static boolean nearRelay(long seed, int cx, int cz, int chunks) {
        Spread s = spots.relays;
        return s != null && s.near(seed, cx, cz, chunks);
    }

    /** The End Cities' spread; null when their set is missing or no random spread. */
    static Spread cities() {
        return spots.cities;
    }

    /** The End Cities' and the Ender Relays' spreads: the ground the terrain leaves alone. Not to be changed. */
    static Spread[] citiesAndRelays() {
        return spots.both;
    }

    /** The Keeper dungeons' salt (their spacing is config). */
    static int keeperSalt() {
        return spots.keeperSalt;
    }

    /** The quarries' salt (their spacing is config). */
    public static int quarrySalt() {
        return spots.quarrySalt;
    }
}

package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lattice.VerticalBiomeRule;
import io.github.rowena151.endoverhaul.lattice.VerticalBiomeRules;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import java.util.EnumSet;
import java.util.Set;

/**
 * The underground's biomes chosen by height (docs/21), registered in this order (the first rule that claims a quart
 * wins, so the cave biomes go before the deep layer that lies under everything): {@code endoverhaul:deep_shelf} under
 * every surface biome from {@code deepLayer.biomeBottom} to {@code deepLayer.biomeTop}.
 */
public final class UnderBiomes {
    private UnderBiomes() {}

    public static final String DEEP_SHELF = "endoverhaul:deep_shelf";

    /** The sculk stretches of the deep layer (2026-12-22). */
    public static final String HUSHED_SHOALS = "endoverhaul:hushed_shoals";

    /** Where real water hangs over the void (2026-12-22). */
    public static final String HANGING_WATERS = "endoverhaul:hanging_waters";

    /** Where a dragon fell through the deep layer (2026-12-22). */
    public static final String BONE_SHOALS = "endoverhaul:bone_shoals";

    private static final Set<EndZones.Zone> ALL = Set.copyOf(EnumSet.allOf(EndZones.Zone.class));

    /** The deep layer: every quart in its band, under any surface biome. */
    public static final VerticalBiomeRule DEEP = new VerticalBiomeRule() {
        @Override public String id() { return DEEP_SHELF; }
        @Override public Set<EndZones.Zone> hosts() { return ALL; }
        @Override public int minY() { return UnderConfig.biomeBottom(); }
        @Override public int maxY() { return UnderConfig.biomeTop(); }
        @Override public boolean test(ClusterLattice lattice, int x, int y, int z) { return true; }
        @Override public String toString() { return "VerticalBiomeRule[" + DEEP_SHELF + "]"; }
    };

    /** Part of the deep layer's band, by column. */
    private static VerticalBiomeRule deepPart(String id, ColumnTest in) {
        return new VerticalBiomeRule() {
            @Override public String id() { return id; }
            @Override public Set<EndZones.Zone> hosts() { return ALL; }
            @Override public int minY() { return UnderConfig.biomeBottom(); }
            @Override public int maxY() { return UnderConfig.biomeTop(); }
            @Override public boolean test(ClusterLattice lattice, int x, int y, int z) { return in.test(lattice, x, z); }
            @Override public String toString() { return "VerticalBiomeRule[" + id + "]"; }
        };
    }

    private interface ColumnTest {
        boolean test(ClusterLattice lattice, int x, int z);
    }

    /** Whether a biome is one of the deep layer's four. */
    public static boolean deep(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome) {
        return biome.is(DEEP_SHELF_KEY) || biome.is(HUSHED_KEY) || biome.is(WATERS_KEY) || biome.is(BONE_KEY);
    }

    /** A small cave biome: its chamber and shaft (grown 2 blocks) wherever {@link CaveSites} puts one of its kind. */
    public static VerticalBiomeRule cave(String id, int minY) {
        return new VerticalBiomeRule() {
            @Override public String id() { return id; }
            @Override public Set<EndZones.Zone> hosts() { return ALL; }
            @Override public int minY() { return minY; }
            @Override public int maxY() { return 200; }
            @Override public boolean test(ClusterLattice lattice, int x, int y, int z) {
                CaveSites.Site s = CaveBiomeDensity.siteAt(lattice, x, y, z, 2);
                return s != null && s.kind().id().equals(id);
            }
            @Override public String toString() { return "VerticalBiomeRule[" + id + "]"; }
        };
    }

    public static final String WEEPING_GROTTO = "endoverhaul:weeping_grotto";
    public static final String LANTERN_HOLLOW = "endoverhaul:lantern_hollow";
    public static final String CRYSTAL_HOLLOW = "endoverhaul:crystal_hollow";
    public static final String DEEP_BREACH = "endoverhaul:deep_breach";
    public static final String HEART_HOLLOW = "endoverhaul:heart_hollow";

    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> DEEP_BREACH_KEY = net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.ResourceLocation.parse(DEEP_BREACH));
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> DEEP_SHELF_KEY = net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.ResourceLocation.parse(DEEP_SHELF));

    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> HUSHED_KEY = net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.ResourceLocation.parse(HUSHED_SHOALS));

    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> GROTTO_KEY = net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.ResourceLocation.parse(WEEPING_GROTTO));
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> WATERS_KEY = net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.ResourceLocation.parse(HANGING_WATERS));

    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> BONE_KEY = net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.ResourceLocation.parse(BONE_SHOALS));

    /** Registers the rules (mod construction). */
    public static void register() {
        VerticalBiomeRules.GLOBAL.register(cave(WEEPING_GROTTO, -40));
        VerticalBiomeRules.GLOBAL.register(cave(LANTERN_HOLLOW, -40));
        VerticalBiomeRules.GLOBAL.register(cave(CRYSTAL_HOLLOW, -40));
        VerticalBiomeRules.GLOBAL.register(cave(DEEP_BREACH, -40));
        VerticalBiomeRules.GLOBAL.register(cave(HEART_HOLLOW, -40));
        VerticalBiomeRules.GLOBAL.register(deepPart(BONE_SHOALS, io.github.rowena151.endoverhaul.worldgen.DragonfallSource::in));
        VerticalBiomeRules.GLOBAL.register(deepPart(HANGING_WATERS, io.github.rowena151.endoverhaul.worldgen.HangingWatersSource::wet));
        VerticalBiomeRules.GLOBAL.register(deepPart(HUSHED_SHOALS, HushedShoals::in));
        VerticalBiomeRules.GLOBAL.register(DEEP);
    }
}

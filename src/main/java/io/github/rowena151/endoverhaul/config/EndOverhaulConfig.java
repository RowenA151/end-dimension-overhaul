package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.scale.DimensionScale;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The mod's config. Lattice and scale values are STARTUP config: read once at launch, before any world loads,
 * because world generation depends on them and changing them under an existing world would move every cluster.
 */
public final class EndOverhaulConfig {
    private EndOverhaulConfig() {}

    public static final ModConfigSpec STARTUP_SPEC;

    private static final ModConfigSpec.IntValue CLUSTER_SPACING;
    private static final ModConfigSpec.DoubleValue JITTER;
    private static final ModConfigSpec.IntValue SPAWN_MIN;
    private static final ModConfigSpec.IntValue SPAWN_MAX;
    private static final ModConfigSpec.IntValue SAT_MIN;
    private static final ModConfigSpec.IntValue SAT_MAX;
    private static final ModConfigSpec.IntValue SAT_DIST_MIN;
    private static final ModConfigSpec.IntValue SAT_DIST_MAX;
    private static final ModConfigSpec.IntValue DOMAIN_MARGIN;
    private static final ModConfigSpec.IntValue END_SCALE;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> DIMENSION_LEVELS;

    public static final ModConfigSpec.IntValue EYRIE_RADIUS;
    public static final ModConfigSpec.IntValue SATELLITE_ISLAND_RADIUS;
    public static final ModConfigSpec.DoubleValue DOMAIN_DEBRIS_THRESHOLD;
    public static final ModConfigSpec.DoubleValue WASTES_DEBRIS_THRESHOLD;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Cluster lattice. Overworld blocks; the End sees every distance multiplied by endScale.",
                "Changing these under an existing world moves every cluster.").push("lattice");
        LatticeSettings d = LatticeSettings.DEFAULT;
        CLUSTER_SPACING = b.comment("Distance between neighbouring clusters (Overworld). 6000 recommended, 4000 for a denser world.")
                .defineInRange("clusterSpacing", d.clusterSpacing(), 2000, 100_000);
        JITTER = b.comment("How far a cluster may move off its grid point, as a fraction of the spacing.")
                .defineInRange("jitter", d.jitter(), 0.0, 0.4);
        SPAWN_MIN = b.comment("The spawn cluster's center is at least this far from (0, 0).")
                .defineInRange("spawnMinDistance", d.spawnMinDistance(), 0, 10_000);
        SPAWN_MAX = b.comment("...and at most this far.").defineInRange("spawnMaxDistance", d.spawnMaxDistance(), 0, 20_000);
        SAT_MIN = b.comment("Fewest satellites per cluster.").defineInRange("minSatellites", d.minSatellites(), 0, 16);
        SAT_MAX = b.comment("Most satellites per cluster.").defineInRange("maxSatellites", d.maxSatellites(), 0, 16);
        SAT_DIST_MIN = b.comment("Closest a satellite sits to its stronghold.").defineInRange("satelliteMinDistance", d.satelliteMinDistance(), 0, 10_000);
        SAT_DIST_MAX = b.comment("Farthest a satellite sits from its stronghold.").defineInRange("satelliteMaxDistance", d.satelliteMaxDistance(), 0, 10_000);
        DOMAIN_MARGIN = b.comment("Domain radius is the farthest satellite plus this.").defineInRange("domainMargin", d.domainMargin(), 0, 10_000);
        END_SCALE = b.comment("End blocks per Overworld block. The design is built on 8.").defineInRange("endScale", d.endScale(), 1, 64);
        b.pop();

        b.comment("Dimension hierarchy. Each step up multiplies coordinates by endScale.").push("scale");
        DIMENSION_LEVELS = b.comment("dimension=level. Add modded dimensions at any level, fractions allowed.")
                .defineListAllowEmpty("dimensionLevels",
                        List.of(DimensionScale.NETHER + "=-1", DimensionScale.OVERWORLD + "=0", DimensionScale.END + "=1"),
                        () -> "modid:dimension=0", o -> o instanceof String s && s.contains("="));
        b.pop();

        b.comment("End terrain.").push("terrain");
        EYRIE_RADIUS = b.comment("Radius of the Eyrie (dragon island) in End blocks.").defineInRange("eyrieRadius", 180, 32, 1000);
        SATELLITE_ISLAND_RADIUS = b.comment("Radius of a satellite island in End blocks.").defineInRange("satelliteIslandRadius", 72, 16, 500);
        DOMAIN_DEBRIS_THRESHOLD = b.comment("Small-island noise threshold inside a domain. Higher is denser; vanilla is -0.9.")
                .defineInRange("domainDebrisThreshold", -0.82, -1.0, 1.0);
        WASTES_DEBRIS_THRESHOLD = b.comment("Small-island noise threshold in the Wastes between domains.")
                .defineInRange("wastesDebrisThreshold", -0.94, -1.0, 1.0);
        b.pop();
        STARTUP_SPEC = b.build();
    }

    private static volatile LatticeSettings latticeCache;
    private static volatile DimensionScale scaleCache;

    public static LatticeSettings lattice() {
        LatticeSettings l = latticeCache;
        if (l == null) {
            try {
                l = new LatticeSettings(CLUSTER_SPACING.get(), JITTER.get(), SPAWN_MIN.get(), SPAWN_MAX.get(), SAT_MIN.get(),
                        SAT_MAX.get(), SAT_DIST_MIN.get(), SAT_DIST_MAX.get(), DOMAIN_MARGIN.get(), END_SCALE.get());
            } catch (IllegalArgumentException | IllegalStateException e) {
                EndOverhaul.LOGGER.error("Invalid lattice config ({}); using defaults", e.getMessage());
                l = LatticeSettings.DEFAULT;
            }
            latticeCache = l;
        }
        return l;
    }

    public static DimensionScale scale() {
        DimensionScale s = scaleCache;
        if (s == null) {
            try {
                s = DimensionScale.parse(END_SCALE.get(), DIMENSION_LEVELS.get(), bad -> EndOverhaul.LOGGER.warn("Ignoring bad dimension level '{}'", bad));
            } catch (IllegalStateException e) {
                s = DimensionScale.vanilla();
            }
            scaleCache = s;
        }
        return s;
    }

    public static double eyrieRadius() {
        return safe(EYRIE_RADIUS, 180);
    }

    public static double satelliteIslandRadius() {
        return safe(SATELLITE_ISLAND_RADIUS, 72);
    }

    public static double domainDebrisThreshold() {
        return safeD(DOMAIN_DEBRIS_THRESHOLD, -0.82);
    }

    public static double wastesDebrisThreshold() {
        return safeD(WASTES_DEBRIS_THRESHOLD, -0.94);
    }

    private static int safe(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static double safeD(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }
}

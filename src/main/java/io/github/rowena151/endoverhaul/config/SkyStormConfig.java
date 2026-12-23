package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.domain.SkyBanks;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The storm banks that drift through the sky layer (Rowen 2026-12-22: the dragon's domain clouds in the sky biomes, at
 * random, moving through all of its heights): {@link SkyBanks}, drawn by {@code client/SkyStorms}. In {@link SkyConfig}'s
 * {@code skyLayer} section under {@code storms}.
 */
public final class SkyStormConfig {
    private SkyStormConfig() {}

    private static ModConfigSpec.BooleanValue ON, SEA;
    private static ModConfigSpec.IntValue CELL, WINDS, BOTTOM, TOP, CLIMB, LIFE, LOBES_MIN, LOBES_MAX, FOG, CLEAR, SHOWS, VIEW, MOST, SEA_CELL, SEA_LOW, SEA_HIGH, SEA_MOST;
    private static ModConfigSpec.DoubleValue CHANCE, SPEED, STRENGTH, OPACITY, TOWERS, GREEN, LAND_LEFT, TALL, SEA_CHANCE, SEA_STRENGTH, SEA_TALL, SEA_DETAIL;

    static void define(ModConfigSpec.Builder b) {
        SkyBanks.Params p = SkyBanks.Params.DEFAULT;
        b.comment("Banks of the dragon domain's storm cloud that drift through the sky layer at every height. Their look (box size, colours,",
                "green tint, churn) is the domain's own, set under domain.deck*. They show only from over the Starveil.").push("storms");
        ON = b.comment("Whether storm banks drift through the sky.").define("banks", true);
        CELL = b.comment("Each wind carries at most one bank per square of this many blocks.").defineInRange("bankCell", (int) p.cell(), 64, 8192);
        CHANCE = b.comment("Chance such a square holds a bank.").defineInRange("bankChance", p.chance(), 0.0, 1.0);
        WINDS = b.comment("Winds that cross the sky, each its own way with its own banks.").defineInRange("winds", p.winds(), 1, 8);
        SPEED = b.comment("A wind's mean speed, blocks a tick (vanilla's clouds: 0.03).").defineInRange("windSpeed", p.speed(), 0.0, 2.0);
        BOTTOM = b.comment("Lowest y a bank's foot sinks to.").defineInRange("bankBottom", (int) p.bottom(), 200, 640);
        TOP = b.comment("Highest y a bank's foot climbs to (its towers stand up to 120 over it).").defineInRange("bankTop", (int) p.top(), 200, 640);
        CLIMB = b.comment("Ticks a bank takes from the lowest height to the highest and back.").defineInRange("bankClimbTicks", (int) p.climb(), 200, 2400000);
        LIFE = b.comment("Ticks from a bank gathering to its thinning away.").defineInRange("bankLifeTicks", (int) p.life(), 200, 2400000);
        LOBES_MIN = b.comment("Fewest storm cells in a bank (each about 70 blocks across).").defineInRange("bankCellsMin", p.lobesMin(), 1, 24);
        LOBES_MAX = b.comment("Most storm cells in a bank.").defineInRange("bankCellsMax", p.lobesMax(), 1, 24);
        STRENGTH = b.comment("How stormy the banks are on average (0 thin and pale, 1 dark and towering).").defineInRange("bankStrength", p.strength(), 0.0, 1.0);
        TALL = b.comment("How many times as tall a bank stands as the same cells in a domain's flat deck.").defineInRange("bankTallness", p.tall(), 0.25, 6.0);
        OPACITY = b.comment("Client: how solid the banks are over what is behind them.").defineInRange("bankOpacity", 0.86, 0.0, 1.0);
        TOWERS = b.comment("Client: share of a full storm's cells in a bank that raise a tower (the domain's deck: deckTowerShare).").defineInRange("bankTowerShare", 0.6, 0.0, 1.0);
        GREEN = b.comment("Client: how green a bank's green boxes are, as a share of the domain deck's (deckGreenTint; in between, violet and green mix to grey).").defineInRange("bankGreen", 1.0, 0.0, 2.0);
        FOG = b.comment("Client: how far you see from deep inside a bank, blocks (0: no fog in them; kill.breathStormFog off turns it off too).").defineInRange("bankFogDistance", 88, 0, 1024);
        CLEAR = b.comment("Client: a bank's boxes this far from the eye or farther are whole, nearer ones shrink and those within a quarter of it are gone, so no cloud stands", "as a flat wall before the islands (blocks; 0: only the box you are in thins).").defineInRange("bankClearing", 64, 0, 512);
        SHOWS = b.comment("Client: islands and creatures up to half this many blocks off show through the banks before them, and less so out to the whole of it", "(0: only those look.clouds.nearLand shows; needs look.clouds.light 1).").defineInRange("bankLandShows", 280, 0, 2048);
        LAND_LEFT = b.comment("Client: how much of a bank is left before such an island.").defineInRange("bankLandLeft", 0.4, 0.0, 1.0);
        VIEW = b.comment("Client: the banks are drawn this far out, or to the far plane if that is nearer, blocks.").defineInRange("bankDrawDistance", 1024, 64, 4096);
        MOST = b.comment("Client: at most this many banks are drawn, the nearest.").defineInRange("bankDrawMax", 24, 0, 256);
        SkyBanks.Params s = SkyBanks.Params.SEA;
        SEA = b.comment("The storm sea: the domain's storm deck under every sky biome, over a living domain or not, its towers standing up among the islands.").define("sea", true);
        SEA_CELL = b.comment("The sea is made of broad banks, at most one per square of this many blocks: smaller joins them closer.").defineInRange("seaCell", (int) s.cell(), 96, 8192);
        SEA_CHANCE = b.comment("Chance such a square holds one: lower tears more holes in the sea.").defineInRange("seaChance", s.chance(), 0.0, 1.0);
        SEA_LOW = b.comment("Lowest y of the sea's foot.").defineInRange("seaBottom", (int) s.bottom(), 200, 640);
        SEA_HIGH = b.comment("Highest y of the sea's foot (its towers stand up to 60 over it).").defineInRange("seaTop", (int) s.top(), 200, 640);
        SEA_STRENGTH = b.comment("How stormy the sea is (0 thin and pale, 1 dark and towering).").defineInRange("seaStrength", s.strength(), 0.0, 1.0);
        SEA_TALL = b.comment("How many times as tall the sea stands as a domain's deck.").defineInRange("seaTallness", s.tall(), 0.25, 6.0);
        SEA_MOST = b.comment("Client: at most this many of the sea's banks are drawn, the nearest.").defineInRange("seaDrawMax", 28, 0, 256);
        SEA_DETAIL = b.comment("Client: how far off the sea keeps its fine boxes, as a share of the drifting banks' own distance: lower draws faster.").defineInRange("seaDetail", 0.35, 0.05, 1.0);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean banks() { return get(ON, true); }
    public static double opacity() { return get(OPACITY, 0.86); }
    public static double towerShare() { return get(TOWERS, 0.6); }
    public static double green() { return get(GREEN, 1.0); }
    public static int fogDistance() { return get(FOG, 88); }
    public static int clearing() { return get(CLEAR, 64); }
    public static int landShows() { return get(SHOWS, 280); }
    public static double landLeft() { return get(LAND_LEFT, 0.4); }
    public static int drawDistance() { return get(VIEW, 1024); }
    public static int drawMax() { return get(MOST, 24); }
    public static float seaDetail() { return get(SEA_DETAIL, 0.35).floatValue(); }
    public static int seaDrawMax() { return get(SEA_MOST, 28); }
    public static boolean sea() { return get(SEA, true); }

    private static volatile SkyBanks.Params cache, seaCache;

    /** The banks' numbers (cached once the spec is loaded). */
    public static SkyBanks.Params params() {
        SkyBanks.Params p = cache;
        if (p != null) return p;
        SkyBanks.Params d = SkyBanks.Params.DEFAULT;
        p = new SkyBanks.Params(get(CELL, (int) d.cell()), get(CHANCE, d.chance()), get(WINDS, d.winds()), get(SPEED, d.speed()), get(BOTTOM, (int) d.bottom()),
                get(TOP, (int) d.top()), get(CLIMB, (int) d.climb()), get(LIFE, (int) d.life()), get(LOBES_MIN, d.lobesMin()), get(LOBES_MAX, d.lobesMax()),
                get(STRENGTH, d.strength()), get(TALL, d.tall()));
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) cache = p;
        return p;
    }

    /** The storm sea's numbers: it shares the drifting banks' lives and sizes otherwise. */
    public static SkyBanks.Params seaParams() {
        SkyBanks.Params p = seaCache;
        if (p != null) return p;
        SkyBanks.Params d = SkyBanks.Params.SEA;
        p = new SkyBanks.Params(get(SEA_CELL, (int) d.cell()), get(SEA_CHANCE, d.chance()), d.winds(), d.speed(), get(SEA_LOW, (int) d.bottom()), get(SEA_HIGH, (int) d.top()),
                d.climb(), d.life(), d.lobesMin(), d.lobesMax(), get(SEA_STRENGTH, d.strength()), get(SEA_TALL, d.tall()), d.salt());
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) seaCache = p;
        return p;
    }
}

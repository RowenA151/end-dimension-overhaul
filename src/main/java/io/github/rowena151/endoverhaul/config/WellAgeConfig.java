package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Wells of three ages (w5 audit, ticket C; docs/07): a well near a domain is half-ruined (BORDER), one deep in the Wastes
 * is grand (OLD), the rest are as they were (COMMON). Every age keeps its full basin and Heart, so every well can be
 * entered and is on the well roads. In {@link EndOverhaulConfig}'s STARTUP spec under {@code wellAges} (world gen reads
 * it); kept in its own class so the big config file only gains a line. What an old well's vault rolls is in its loot table.
 */
public final class WellAgeConfig {
    private WellAgeConfig() {}

    private static ModConfigSpec.BooleanValue ON, PLINTH;
    private static ModConfigSpec.DoubleValue BORDER_PAST, OLD_PAST, JITTER, RIM_LOSS, PAVING, SCULK, OLD_GENEROSITY, BORDER_REFILL;
    private static ModConfigSpec.IntValue TEARS_MIN, TEARS_MAX, TEAR_MIN_R, TEAR_MAX_R, RUBBLE_MIN, RUBBLE_MAX, COLUMNS_MIN, COLUMNS_MAX, COLUMN_R_MIN,
            COLUMN_R_MAX, VAULT_R;
    private static ModConfigSpec.ConfigValue<String> LOOT;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Wells of three ages (w5 ticket C): a well near a domain is half-ruined (border), one deep in the Wastes is grand (old),",
                "the rest are common. Every age keeps its full 3x3 basin and Heart, so every well can be entered and every one is on the well roads.",
                "World gen reads the thresholds and the build; new wells only.").push("wellAges");
        ON = b.comment("Whether wells have ages at all (off: every well is common).").define("enabled", true);
        BORDER_PAST = b.comment("A well fewer than this many End blocks past every domain's edge (after the jitter) is a border well (about 12% of wells).")
                .defineInRange("borderPast", 1250.0, 0.0, 100000.0);
        OLD_PAST = b.comment("A well at least this many End blocks past every domain's edge (after the jitter) is an old well (about 35% of wells).")
                .defineInRange("oldPast", 5500.0, 0.0, 100000.0);
        JITTER = b.comment("Seeded jitter added to a well's distance before it is aged, End blocks, full width (half each way), so the ages' edges are not rings.")
                .defineInRange("jitter", 600.0, 0.0, 10000.0);
        RIM_LOSS = b.comment("Share of a border well's rim stones that are gone (never its basin: it can still be entered).").defineInRange("borderRimLoss", 0.5, 0.0, 1.0);
        PAVING = b.comment("A border well's apron paving, as a share of a common well's.").defineInRange("borderPavingShare", 0.4, 0.0, 1.0);
        SCULK = b.comment("A border well's sculk, as a share of a common well's.").defineInRange("borderSculkShare", 0.5, 0.0, 1.0);
        TEARS_MIN = b.comment("Fewest Dimensional Tears standing near a border well.").defineInRange("borderTearsMin", 1, 0, 6);
        TEARS_MAX = b.comment("Most Dimensional Tears standing near a border well.").defineInRange("borderTearsMax", 2, 0, 6);
        TEAR_MIN_R = b.comment("A border well's tears stand at least this many blocks from its Heart.").defineInRange("borderTearMinRadius", 6, 4, 13);
        TEAR_MAX_R = b.comment("A border well's tears stand at most this many blocks from its Heart.").defineInRange("borderTearMaxRadius", 10, 4, 13);
        RUBBLE_MIN = b.comment("Fewest heaps of Fragment Rubble (salvage: fragments, a bottle of XP) on a border well's broken rim.").defineInRange("borderRubbleMin", 1, 0, 8);
        RUBBLE_MAX = b.comment("Most heaps of Fragment Rubble on a border well's broken rim.").defineInRange("borderRubbleMax", 3, 0, 8);
        PLINTH = b.comment("Whether an old well's basin sits in a stepped two-course plinth (a whole rim, a curb of stairs and a ring of paving).").define("oldPlinth", true);
        COLUMNS_MIN = b.comment("Fewest standing First columns (void slate base, purpur pillar, an End Rod cap) round an old well.").defineInRange("oldColumnsMin", 4, 0, 8);
        COLUMNS_MAX = b.comment("Most standing First columns round an old well.").defineInRange("oldColumnsMax", 6, 0, 8);
        COLUMN_R_MIN = b.comment("An old well's columns stand at least this many blocks from its Heart.").defineInRange("oldColumnRadiusMin", 11, 6, 13);
        COLUMN_R_MAX = b.comment("An old well's columns stand at most this many blocks from its Heart.").defineInRange("oldColumnRadiusMax", 12, 6, 13);
        VAULT_R = b.comment("An old well's reliquary niche (its Cracked Vault) stands this many blocks from its Heart.").defineInRange("oldVaultRadius", 10, 6, 12);
        LOOT = b.comment("Loot table of an old well's Cracked Vault (opens once for each player; empty: no vault).")
                .define("oldVaultLoot", "endoverhaul:vault/first_well_old", o -> o instanceof String s && (s.isEmpty() || ResourceLocation.tryParse(s) != null));
        OLD_GENEROSITY = b.comment("Added to the First's generosity for an offering at an old well (one step kinder).").defineInRange("oldGenerosity", 0.1, -1.0, 1.0);
        BORDER_REFILL = b.comment("A border well's refill time, as a multiple of first.wellRefillTicks (1: as any well; more: a failing well is slower).")
                .defineInRange("borderRefillFactor", 1.0, 0.1, 10.0);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean enabled() { return get(ON, true); }

    /** The age thresholds for {@link FirstWellSites#age}. */
    public static FirstWellSites.Ages ages() {
        return new FirstWellSites.Ages(get(BORDER_PAST, 1250.0), get(OLD_PAST, 5500.0), get(JITTER, 600.0));
    }

    /** The age of the well whose Heart stands at End (x, z) of the world with {@code seed}: COMMON with ages off. */
    public static FirstWellSites.Age age(long seed, int x, int z) {
        if (!enabled()) return FirstWellSites.Age.COMMON;
        return FirstWellSites.age(io.github.rowena151.endoverhaul.lattice.EndLattice.forSeed(seed), x, z, ages());
    }

    public static double borderRimLoss() { return get(RIM_LOSS, 0.5); }
    public static double borderPavingShare() { return get(PAVING, 0.4); }
    public static double borderSculkShare() { return get(SCULK, 0.5); }
    public static int borderTearsMin() { return Math.min(get(TEARS_MIN, 1), get(TEARS_MAX, 2)); }
    public static int borderTearsMax() { return Math.max(get(TEARS_MIN, 1), get(TEARS_MAX, 2)); }
    public static int borderTearMinRadius() { return Math.min(get(TEAR_MIN_R, 6), get(TEAR_MAX_R, 10)); }
    public static int borderTearMaxRadius() { return Math.max(get(TEAR_MIN_R, 6), get(TEAR_MAX_R, 10)); }
    public static int borderRubbleMin() { return Math.min(get(RUBBLE_MIN, 1), get(RUBBLE_MAX, 3)); }
    public static int borderRubbleMax() { return Math.max(get(RUBBLE_MIN, 1), get(RUBBLE_MAX, 3)); }
    public static boolean oldPlinth() { return get(PLINTH, true); }
    public static int oldColumnsMin() { return Math.min(get(COLUMNS_MIN, 4), get(COLUMNS_MAX, 6)); }
    public static int oldColumnsMax() { return Math.max(get(COLUMNS_MIN, 4), get(COLUMNS_MAX, 6)); }
    public static int oldColumnRadiusMin() { return Math.min(get(COLUMN_R_MIN, 11), get(COLUMN_R_MAX, 12)); }
    public static int oldColumnRadiusMax() { return Math.max(get(COLUMN_R_MIN, 11), get(COLUMN_R_MAX, 12)); }
    public static int oldVaultRadius() { return get(VAULT_R, 10); }
    public static double oldGenerosity() { return get(OLD_GENEROSITY, 0.1); }
    public static double borderRefillFactor() { return get(BORDER_REFILL, 1.0); }

    /** The old well vault's loot table, or null for no vault. */
    public static ResourceKey<LootTable> oldVaultLoot() {
        String s = get(LOOT, "endoverhaul:vault/first_well_old");
        ResourceLocation id = s.isEmpty() ? null : ResourceLocation.tryParse(s);
        return id == null ? null : ResourceKey.create(Registries.LOOT_TABLE, id);
    }
}

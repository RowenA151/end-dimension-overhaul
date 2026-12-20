package io.github.rowena151.endoverhaul.config;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Nothing generated is empty (structure audit 2026-12-19, ticket D): the Rift crypt's reliquary vault and the Threshold
 * Stronghold's barrels and lecterns. In {@link EndOverhaulConfig}'s STARTUP spec under {@code structureLoot}; kept in its
 * own class so the big config file only gains a line. What each container rolls (chances and counts) is in its loot table.
 */
public final class StructureLootConfig {
    private StructureLootConfig() {}

    private static ModConfigSpec.BooleanValue CRYPT_VAULT;
    private static ModConfigSpec.ConfigValue<String> SUPPLIES, GUARDROOM, SURVEY;
    private static ModConfigSpec.DoubleValue LECTERN_BOOK;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Structure loot (structure audit ticket D): what the Rift crypt's reliquary and the Threshold Stronghold's barrels and",
                "lecterns hold (world gen). Chances and counts are in the loot tables named here.").push("structureLoot");
        CRYPT_VAULT = b.comment("Whether a Rift crypt's reliquary has a Cracked Vault (loot table endoverhaul:vault/rift_crypt, once per player) in",
                "its middle urn's place, its reward for passing the shulker gallery.").define("cryptVault", true);
        SUPPLIES = b.comment("Loot table of the Threshold storeroom's and cells' barrels (empty: none).")
                .define("strongholdSupplies", "endoverhaul:chests/threshold_supplies", StructureLootConfig::validTable);
        GUARDROOM = b.comment("Loot table of the Threshold guardroom's barrels (empty: none).")
                .define("strongholdGuardroom", "endoverhaul:chests/threshold_guardroom", StructureLootConfig::validTable);
        SURVEY = b.comment("Loot table of the Threshold map room's barrels: paper, maps, a compass or spyglass now and then, a survey book (empty: none).")
                .define("strongholdSurvey", "endoverhaul:chests/threshold_survey", StructureLootConfig::validTable);
        LECTERN_BOOK = b.comment("Chance each Threshold lectern (survey library, map room) holds one of the builders' survey books.")
                .defineInRange("lecternBookChance", 1.0, 0.0, 1.0);
        b.pop();
    }

    private static boolean validTable(Object o) {
        return o instanceof String s && (s.isEmpty() || ResourceLocation.tryParse(s) != null);
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static ResourceKey<LootTable> table(ModConfigSpec.ConfigValue<String> v, String fallback) {
        String s = get(v, fallback);
        ResourceLocation id = s.isEmpty() ? null : ResourceLocation.tryParse(s);
        return id == null ? null : ResourceKey.create(Registries.LOOT_TABLE, id);
    }

    public static boolean cryptVault() { return get(CRYPT_VAULT, true); }
    /** The storeroom's and cells' barrel table, or null for none. */
    public static ResourceKey<LootTable> strongholdSupplies() { return table(SUPPLIES, "endoverhaul:chests/threshold_supplies"); }
    public static ResourceKey<LootTable> strongholdGuardroom() { return table(GUARDROOM, "endoverhaul:chests/threshold_guardroom"); }
    public static ResourceKey<LootTable> strongholdSurvey() { return table(SURVEY, "endoverhaul:chests/threshold_survey"); }
    public static double lecternBookChance() { return get(LECTERN_BOOK, 1.0); }
}

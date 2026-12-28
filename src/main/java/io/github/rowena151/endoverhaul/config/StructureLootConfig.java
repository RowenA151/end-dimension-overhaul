package io.github.rowena151.endoverhaul.config;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Nothing generated is empty (structure audit 2026-12-19, ticket D): the Rift crypt's reliquary vault and the Threshold
 * Stronghold's barrels. In {@link EndOverhaulConfig}'s STARTUP spec under {@code structureLoot}; kept in its
 * own class so the big config file only gains a line. What each container rolls (chances and counts) is in its loot table.
 */
public final class StructureLootConfig {
    private StructureLootConfig() {}

    private static ModConfigSpec.BooleanValue CRYPT_VAULT;
    private static ModConfigSpec.ConfigValue<String> SUPPLIES, GUARDROOM, SURVEY, STUDY;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Structure loot (structure audit ticket D): what the Rift crypt's reliquary and the Threshold Stronghold's barrels",
                "hold (world gen). Chances and counts are in the loot tables named here.").push("structureLoot");
        CRYPT_VAULT = b.comment("Whether a Rift crypt's reliquary has a Cracked Vault (loot table endoverhaul:vault/rift_crypt, once per player) in",
                "its middle urn's place, its reward for passing the shulker gallery.").define("cryptVault", true);
        SUPPLIES = b.comment("Loot table of the Threshold storeroom's and cells' barrels (empty: none).")
                .define("strongholdSupplies", "endoverhaul:chests/threshold_supplies", StructureLootConfig::validTable);
        GUARDROOM = b.comment("Loot table of the Threshold guardroom's barrels (empty: none).")
                .define("strongholdGuardroom", "endoverhaul:chests/threshold_guardroom", StructureLootConfig::validTable);
        SURVEY = b.comment("Loot table of the Threshold map room's barrels: paper, maps, a compass or spyglass now and then (empty: none).")
                .define("strongholdSurvey", "endoverhaul:chests/threshold_survey", StructureLootConfig::validTable);
        STUDY = b.comment("Loot table of the storeroom's barrels in an Evoker's study: what it gathered for its work (empty: none).")
                .define("strongholdStudy", "endoverhaul:chests/threshold_study", StructureLootConfig::validTable);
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
    public static ResourceKey<LootTable> strongholdStudy() { return table(STUDY, "endoverhaul:chests/threshold_study"); }
}

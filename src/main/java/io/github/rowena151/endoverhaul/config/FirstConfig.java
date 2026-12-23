package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.first.WellMusic;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The First's table (gameplay audit 2026-12-19, ticket A): End offerings, horns and music at a well, credit for an
 * Aberrant laid to rest, gates mended by a well, and the Peeled's drop. In {@link EndOverhaulConfig}'s STARTUP spec
 * under {@code firstTable} and {@code peeledDrops}; kept in its own class so the big config file only gains a line.
 */
public final class FirstConfig {
    private FirstConfig() {}

    private static ModConfigSpec.DoubleValue SCALE_RARE, HOARD_RARE, CLUSTER_RARE, CRYSTAL_RARE, EYE_RARE, SMALL_GEN, SMALL_MOTE, HORN_MAX, NOTE_STEP, NOTE_MAX,
            JUKEBOX, JUKEBOX_OWN, ABERRANT_GEN, ABERRANT_SHARD, FRAGMENT_GEN, FRAGMENT_TRINKET;
    private static ModConfigSpec.IntValue SCALES_PER_DAY, HOARDS_PER_DAY, CLUSTERS_PER_DAY, HOARD_CHARGE, SMALL_TICKS, HORN_RANGE, HORN_TICKS, NOTE_TICKS, LISTEN_TICKS, JUKEBOX_LINGER, ABERRANT_RADIUS,
            ABERRANT_TICKS, MEND_TICKS, MEND_RADIUS, PEELED_XP, FRAGMENT_TICKS, FRAGMENTS_PER_DAY;
    private static ModConfigSpec.ConfigValue<List<? extends String>> HORNS, ASK_TABLE;
    private static ModConfigSpec.BooleanValue ASKS_ON;
    private static ModConfigSpec.DoubleValue ASK_OLD_COUNT, ASK_BORDER_COUNT, ASK_FAVOUR;
    private static ModConfigSpec.IntValue ASK_OLD_ROLLS, ASK_PER_PLAYER, ASK_FAVOUR_TICKS, ASK_DAY;
    private static ModConfigSpec.ConfigValue<String> ASK_LOOT;
    static final List<String> DEFAULT_ASKS = List.of("endoverhaul:dragon_scale*3=3", "endoverhaul:wyrm_scale*6=3", "endoverhaul:vaulter_husk*4=2",
            "endoverhaul:chorus_litter*16=2", "endoverhaul:duskcap_sprouts*6=2", "endoverhaul:cooked_drifter_fillet*4=2", "endoverhaul:cooked_voidfish*4=2", "endoverhaul:cooked_shellmeat*4=1", "endoverhaul:cooked_skyfin*4=2", "endoverhaul:cooked_knucklebone_claw*4=2", "endoverhaul:cooked_grazer_flank*4=2",
            "endoverhaul:breath_gel*8=2", "endoverhaul:tendril_pods*8=1", "endoverhaul:moth_dust*8=1",
            "endoverhaul:shelf_crystal*4=2", "minecraft:phantom_membrane*2=1", "minecraft:ender_pearl*4=2",
            "endoverhaul:abyss_moss*8=1", "endoverhaul:hoard_crystal*2=3", "endoverhaul:void_tears_bottle*4=2", "minecraft:amethyst_shard*8=1", "minecraft:string*12=1",
            "endoverhaul:duskcap*12=2",
            // Dec 21 (Obsidian Wastes): the quarries are where you fill it
            "minecraft:crying_obsidian*6=2",
            // Dec 21 (Heart Hollow): the Heart Tree's pods
            "endoverhaul:pulse_pod*4=1");
    private static final List<String> DEFAULT_HORNS = List.of("minecraft:ponder_goat_horn=0.2", "minecraft:sing_goat_horn=0.3",
            "minecraft:seek_goat_horn=0.1", "minecraft:feel_goat_horn=0.25", "minecraft:admire_goat_horn=-0.15", "minecraft:call_goat_horn=-0.3",
            "minecraft:yearn_goat_horn=0.35", "minecraft:dream_goat_horn=0.4");

    /** Defines the sections; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The First's table (docs/07, Offerings): what End things thrown into a Void Well bring back, how horns, note blocks and",
                "jukebox music near a well sway the First, the credit an Aberrant laid to rest earns, and worn Rift Gates mended beside a well.",
                "Generosity from all of these adds to the night, moon, trinket and Elder terms and is clamped to [-1, 1] (first.swing sets its reach).")
                .push("firstTable");
        SCALE_RARE = b.comment("Dragon Scale: chance of the rarer answer (a First Trinket) instead of an Architectural Fragment.").defineInRange("scaleRareChance", 0.1, 0.0, 1.0);
        SCALES_PER_DAY = b.comment("Dragon Scales one well takes in a day (24000 ticks from the first); more float back (0: none taken).")
                .defineInRange("scalesPerDay", 4, 0, 64);
        HOARD_RARE = b.comment("Hoard Crystal: chance of the rarer answer (a Sealed First Liquid) instead of three First Liquid.").defineInRange("hoardRareChance", 0.25, 0.0, 1.0);
        HOARDS_PER_DAY = b.comment("Hoard Crystals one well takes in a day (24000 ticks from the first); more float back (0: none taken). A Hoard Crystal",
                "can be steeped from any XP, so this is what keeps an XP farm from pouring out First Liquid without limit.").defineInRange("hoardsPerDay", 3, 0, 64);
        HOARD_CHARGE = b.comment("Sculk charge an offered Hoard Crystal gives the well's catalyst (the XP in it spent).").defineInRange("hoardCatalystCharge", 40, 0, 1000);
        CLUSTER_RARE = b.comment("Shelf Crystal Cluster: chance of the rarer answer (a Drifting Ender Eye) instead of a Bottled Void Mote.")
                .defineInRange("clusterRareChance", 0.15, 0.0, 1.0);
        CLUSTERS_PER_DAY = b.comment("Shelf Crystal Clusters one well takes in a day; more float back (0: none taken). Clusters grow from XP in a placed",
                "Drift field, so this keeps a crystal bed from flooding motes and Drifting Ender Eyes.").defineInRange("clustersPerDay", 6, 0, 64);
        CRYSTAL_RARE = b.comment("End Crystal: chance of the rarer answer (a Sealed First Liquid) instead of First Liquid.").defineInRange("endCrystalRareChance", 0.2, 0.0, 1.0);
        EYE_RARE = b.comment("Eye of Ender: chance it comes back a Drifting Ender Eye (else it is taken for nothing).").defineInRange("enderEyeRareChance", 0.15, 0.0, 1.0);
        SMALL_GEN = b.comment("Small End gifts (#endoverhaul:first_small_offerings: Wyrm Scale, Breath Gel, a fillet...): generosity one adds at that well",
                "for smallGiftTicks (does not stack; another refreshes it).").defineInRange("smallGiftGenerosity", 0.15, 0.0, 2.0);
        SMALL_TICKS = b.comment("Ticks a small gift's generosity lasts.").defineInRange("smallGiftTicks", 2400, 0, 240000);
        SMALL_MOTE = b.comment("Chance a small gift is answered with a Bottled Void Mote.").defineInRange("smallGiftMoteChance", 0.05, 0.0, 1.0);
        FRAGMENT_GEN = b.comment("An Architectural Fragment given back to a well (the First's own stone, from arrival courts, shrines and cities): generosity",
                "it adds there for fragmentTicks (does not stack; another refreshes it). Usually nothing comes back.").defineInRange("fragmentGenerosity", 0.1, 0.0, 2.0);
        FRAGMENT_TICKS = b.comment("Ticks a returned fragment's generosity lasts.").defineInRange("fragmentTicks", 2400, 0, 240000);
        FRAGMENT_TRINKET = b.comment("Chance a returned fragment is answered with a First Trinket.").defineInRange("fragmentTrinketChance", 0.03, 0.0, 1.0);
        FRAGMENTS_PER_DAY = b.comment("Fragments one well takes in a day (24000 ticks from the first); more float back (0: none taken).")
                .defineInRange("fragmentsPerDay", 16, 0, 1024);
        HORN_RANGE = b.comment("A goat horn, note block or jukebox within this many blocks of a well's heart is heard by its First (0: none).")
                .defineInRange("musicRange", 24, 0, 128);
        HORNS = b.comment("Generosity each goat horn adds at a well for hornTicks, instrument id=value (negative cools them; the last horn heard counts).")
                .defineListAllowEmpty("hornGenerosity", DEFAULT_HORNS, () -> "minecraft:ponder_goat_horn=0.2", o -> o instanceof String s && s.contains("="));
        HORN_MAX = b.comment("Largest generosity (either way) one horn can add, whatever hornGenerosity says.").defineInRange("hornMax", 0.5, 0.0, 2.0);
        HORN_TICKS = b.comment("Ticks a horn's sway lasts at the well.").defineInRange("hornTicks", 2400, 0, 240000);
        NOTE_STEP = b.comment("Generosity each note block note adds or takes: notes in tune with the First's F# (unison, fifth) count fully, fourths and",
                "thirds by half, a semitone or the tritone against it counts against them.").defineInRange("noteStep", 0.04, 0.0, 1.0);
        NOTE_MAX = b.comment("Most generosity (either way) note blocks build up at a well.").defineInRange("noteMax", 0.3, 0.0, 2.0);
        NOTE_TICKS = b.comment("Ticks the notes' sway lasts after the last note heard (then it is forgotten).").defineInRange("noteTicks", 1200, 0, 240000);
        LISTEN_TICKS = b.comment("Ticks the First stand still and face a note block, jukebox or horn they hear.").defineInRange("listenTicks", 60, 0, 1200);
        JUKEBOX = b.comment("Generosity a jukebox playing near a well adds while it plays.").defineInRange("jukeboxGenerosity", 0.2, 0.0, 2.0);
        JUKEBOX_OWN = b.comment("Generosity while the jukebox plays this mod's disc Lattice instead (a song of their own sky).").defineInRange("jukeboxLatticeGenerosity", 0.4, 0.0, 2.0);
        JUKEBOX_LINGER = b.comment("Ticks a jukebox's sway lingers after its last playing pulse.").defineInRange("jukeboxLingerTicks", 100, 20, 24000);
        ABERRANT_RADIUS = b.comment("An Aberrant a player kills within this many blocks of one of the First earns that First's well credit (0: never).")
                .defineInRange("aberrantCreditRadius", 32, 0, 256);
        ABERRANT_GEN = b.comment("Generosity an Aberrant laid to rest adds at each well whose First saw it.").defineInRange("aberrantGenerosity", 0.4, 0.0, 2.0);
        ABERRANT_TICKS = b.comment("Ticks that credit lasts (24000: a day).").defineInRange("aberrantCreditTicks", 24000, 0, 720000);
        ABERRANT_SHARD = b.comment("Chance such an Aberrant leaves an Echo Shard (what a First leaves when it fades).").defineInRange("aberrantShardChance", 0.5, 0.0, 1.0);
        MEND_TICKS = b.comment("Ticks between the First's mending of a worn Rift Gate placed near their well: one move of wear each time (half as long",
                "with a Mender at the well; 0: never).").defineInRange("gateMendTicks", 6000, 0, 720000);
        MEND_RADIUS = b.comment("A placed Rift Gate within this many blocks of a well's heart is mended by its First.").defineInRange("gateMendRadius", 12, 1, 64);
        b.pop();
        b.comment("The Wellkeeper asks (w6 ticket B, docs/07): each well asks one of the End's everyday drops a day, shown by what its Wellkeeper holds.",
                "Use the asked item on the Wellkeeper to hand it over; the whole count answers the ask and rolls the reward table. Each player answers",
                "each well's ask once, and only so many asks a day in all.").push("firstAsks");
        ASKS_ON = b.comment("Whether wells ask at all.").define("enabled", true);
        ASK_TABLE = b.comment("What a well may ask for, id*count=weight (count optional). Malformed lines and unknown items are skipped.")
                .defineListAllowEmpty("table", DEFAULT_ASKS, () -> "endoverhaul:dragon_scale*3=3", o -> o instanceof String s && s.contains("="));
        ASK_OLD_COUNT = b.comment("An old well asks this many times the count (rounded up).").defineInRange("oldCountFactor", 1.5, 0.1, 10.0);
        ASK_OLD_ROLLS = b.comment("Times an old well's answered ask rolls the reward table.").defineInRange("oldRewardRolls", 2, 1, 8);
        ASK_BORDER_COUNT = b.comment("A border (failing) well asks this many times the count (rounded up, at least 1).").defineInRange("borderCountFactor", 0.5, 0.1, 10.0);
        ASK_PER_PLAYER = b.comment("Asks one player may answer in a day (24000 ticks from their first), across all wells (0: none).")
                .defineInRange("perPlayerPerDay", 4, 0, 64);
        ASK_FAVOUR = b.comment("Generosity an answered ask adds to that well's offerings for favourTicks (does not stack; another refreshes it).")
                .defineInRange("favourGenerosity", 0.1, 0.0, 2.0);
        ASK_FAVOUR_TICKS = b.comment("Ticks an answered ask's favour lasts.").defineInRange("favourTicks", 24000, 0, 720000);
        ASK_DAY = b.comment("Ticks an ask stands before the well asks for something else (each well turns over at its own seeded hour).")
                .defineInRange("dayTicks", 24000, 1200, 720000);
        ASK_LOOT = b.comment("Loot table an answered ask rolls, dropped to the player (empty: no reward).")
                .define("rewardLoot", "endoverhaul:first/well_ask", o -> o instanceof String s && (s.isEmpty() || net.minecraft.resources.ResourceLocation.tryParse(s) != null));
        b.pop();
        b.comment("What a Peeled drops (docs/19).").push("peeledDrops");
        PEELED_XP = b.comment("XP a Peeled gives when a player kills it (an Enderman gives 5).").defineInRange("xp", 10, 0, 1000);
        b.pop();
    }

    private static int safe(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static double safeD(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double scaleRareChance() { return safeD(SCALE_RARE, 0.1); }
    public static int scalesPerDay() { return safe(SCALES_PER_DAY, 4); }
    public static double hoardRareChance() { return safeD(HOARD_RARE, 0.25); }
    public static int hoardsPerDay() { return safe(HOARDS_PER_DAY, 3); }
    public static int clustersPerDay() { return safe(CLUSTERS_PER_DAY, 6); }
    public static int hoardCatalystCharge() { return safe(HOARD_CHARGE, 40); }
    public static double clusterRareChance() { return safeD(CLUSTER_RARE, 0.15); }
    public static double endCrystalRareChance() { return safeD(CRYSTAL_RARE, 0.2); }
    public static double enderEyeRareChance() { return safeD(EYE_RARE, 0.15); }
    public static double smallGiftGenerosity() { return safeD(SMALL_GEN, 0.15); }
    public static int smallGiftTicks() { return safe(SMALL_TICKS, 2400); }
    public static double smallGiftMoteChance() { return safeD(SMALL_MOTE, 0.05); }
    public static double fragmentGenerosity() { return safeD(FRAGMENT_GEN, 0.1); }
    public static int fragmentTicks() { return safe(FRAGMENT_TICKS, 2400); }
    public static double fragmentTrinketChance() { return safeD(FRAGMENT_TRINKET, 0.03); }
    public static int fragmentsPerDay() { return safe(FRAGMENTS_PER_DAY, 16); }
    public static int musicRange() { return safe(HORN_RANGE, 24); }
    public static double hornMax() { return safeD(HORN_MAX, 0.5); }
    public static int hornTicks() { return safe(HORN_TICKS, 2400); }
    public static double noteStep() { return safeD(NOTE_STEP, 0.04); }
    public static double noteMax() { return safeD(NOTE_MAX, 0.3); }
    public static int noteTicks() { return safe(NOTE_TICKS, 1200); }
    public static int listenTicks() { return safe(LISTEN_TICKS, 60); }
    public static double jukeboxGenerosity() { return safeD(JUKEBOX, 0.2); }
    public static double jukeboxLatticeGenerosity() { return safeD(JUKEBOX_OWN, 0.4); }
    public static int jukeboxLingerTicks() { return safe(JUKEBOX_LINGER, 100); }
    public static int aberrantCreditRadius() { return safe(ABERRANT_RADIUS, 32); }
    public static double aberrantGenerosity() { return safeD(ABERRANT_GEN, 0.4); }
    public static int aberrantCreditTicks() { return safe(ABERRANT_TICKS, 24000); }
    public static double aberrantShardChance() { return safeD(ABERRANT_SHARD, 0.5); }
    public static int gateMendTicks() { return safe(MEND_TICKS, 6000); }
    public static int gateMendRadius() { return safe(MEND_RADIUS, 12); }
    public static int peeledXp() { return safe(PEELED_XP, 10); }

    public static boolean asksOn() {
        try {
            return ASKS_ON == null || ASKS_ON.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }
    public static int askPerPlayerPerDay() { return safe(ASK_PER_PLAYER, 4); }
    public static double askFavourGenerosity() { return safeD(ASK_FAVOUR, 0.1); }
    public static int askFavourTicks() { return safe(ASK_FAVOUR_TICKS, 24000); }
    public static int askDayTicks() { return safe(ASK_DAY, 24000); }

    /** How an ask scales with the well's age ({@code firstAsks.oldCountFactor}, {@code oldRewardRolls}, {@code borderCountFactor}). */
    public static io.github.rowena151.endoverhaul.first.WellAsks.Ages askAges() {
        return new io.github.rowena151.endoverhaul.first.WellAsks.Ages(safeD(ASK_OLD_COUNT, 1.5), safe(ASK_OLD_ROLLS, 2), safeD(ASK_BORDER_COUNT, 0.5));
    }

    /** The reward table an answered ask rolls, or null for none. */
    public static net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> askRewardLoot() {
        String s;
        try {
            s = ASK_LOOT == null ? "endoverhaul:first/well_ask" : ASK_LOOT.get();
        } catch (IllegalStateException e) {
            s = "endoverhaul:first/well_ask";
        }
        var id = s.isEmpty() ? null : net.minecraft.resources.ResourceLocation.tryParse(s);
        return id == null ? null : net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, id);
    }

    private static volatile List<io.github.rowena151.endoverhaul.first.TrinketGifts.Gift> askCache;
    private static volatile List<? extends String> askCacheFrom;

    /** The ask table ({@code firstAsks.table}), parsed. */
    public static List<io.github.rowena151.endoverhaul.first.TrinketGifts.Gift> askTable() {
        List<? extends String> raw;
        try {
            raw = ASK_TABLE == null ? DEFAULT_ASKS : ASK_TABLE.get();
        } catch (IllegalStateException e) {
            raw = DEFAULT_ASKS;
        }
        if (raw == askCacheFrom && askCache != null) return askCache;
        var t = io.github.rowena151.endoverhaul.first.TrinketGifts.parse(raw);
        askCache = t;
        askCacheFrom = raw;
        return t;
    }

    private static volatile java.util.Map<String, Double> hornCache;
    private static volatile List<? extends String> hornCacheFrom;

    /** The horn table ({@code firstTable.hornGenerosity}), parsed and clamped to {@link #hornMax}. */
    public static java.util.Map<String, Double> hornTable() {
        List<? extends String> raw;
        try {
            raw = HORNS == null ? DEFAULT_HORNS : HORNS.get();
        } catch (IllegalStateException e) {
            raw = DEFAULT_HORNS;
        }
        if (raw == hornCacheFrom && hornCache != null) return hornCache;
        var t = WellMusic.parseHorns(raw, hornMax());
        hornCache = t;
        hornCacheFrom = raw;
        return t;
    }

    /** The odds for the End rows of the offering table. */
    public static io.github.rowena151.endoverhaul.first.Offerings.EndOdds endOdds() {
        return new io.github.rowena151.endoverhaul.first.Offerings.EndOdds(scaleRareChance(), hoardRareChance(), clusterRareChance(), endCrystalRareChance(),
                enderEyeRareChance());
    }
}

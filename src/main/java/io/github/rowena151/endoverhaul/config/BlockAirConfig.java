package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * How many blocks it takes to make a place's air (2026-12-23, Rowen: effects come from the things in a biome, not the
 * biome). Client numbers, in {@link EndOverhaulConfig}'s spec under {@code blockAir}. A block counts less the further it
 * is from you, to nothing at {@code reach}; fewer than the number here make the effect that much weaker.
 */
public final class BlockAirConfig {
    private BlockAirConfig() {}

    private static ModConfigSpec.IntValue SECTIONS, REACH, KELP, DUSKCAP, UPFALL, POOLS, ASH, ROOSTS, AMETHYST, SLATE;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The blocks that make a place's mist, motes and ash (client): take them away and the air clears, build with them and it follows.").push("blockAir");
        SECTIONS = b.comment("Chunk sections looked through a tick for such blocks (the 125 round you in turn).").defineInRange("sectionsPerTick", 4, 1, 125);
        REACH = b.comment("Blocks away at which one no longer counts.").defineInRange("reach", 40, 8, 48);
        KELP = full(b, "voidTendrils", 200, "Void Tendrils and Tendril Mats for all the drifting light (growth.kelpMotes).");
        DUSKCAP = full(b, "duskcaps", 300, "Duskcap blocks for the whole lilac mist and all the spores.");
        UPFALL = full(b, "upfallCrystals", 12, "Upfall Crystals and Clusters for all the motes that fall upward.");
        POOLS = full(b, "fenPools", 30, "Wet Fen Silt (a pool's floor) for the whole of a Breath Fen's haze.");
        ASH = full(b, "fenAsh", 150, "Fen Ash, Ashen Moss and dry Fen Silt for the whole of a dead fen's grey air.");
        ROOSTS = full(b, "mothRoosts", 4, "Moth Roosts with moths in them for all of a Lantern Hollow's lifting light.");
        AMETHYST = full(b, "amethyst", 120, "Amethyst Blocks for all the glints of a Crystal Hollow.");
        SLATE = full(b, "breathingSlate", 4, "Breathing Slate for all the pale flecks of a Deep Breach's draft.");
        b.pop();
    }

    private static ModConfigSpec.IntValue full(ModConfigSpec.Builder b, String name, int n, String what) {
        return b.comment(what).defineInRange(name, n, 1, 100000);
    }

    private static int get(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int sections() { return get(SECTIONS, 4); }
    public static int reach() { return get(REACH, 40); }
    public static int kelp() { return get(KELP, 200); }
    public static int duskcap() { return get(DUSKCAP, 300); }
    public static int upfall() { return get(UPFALL, 12); }
    public static int pools() { return get(POOLS, 30); }
    public static int ash() { return get(ASH, 150); }
    public static int roosts() { return get(ROOSTS, 4); }
    public static int amethyst() { return get(AMETHYST, 120); }
    public static int slate() { return get(SLATE, 4); }
}

package io.github.rowena151.endoverhaul.lith;

import java.util.Locale;

/**
 * What a Lith carries on its back and underside: it takes on what lives along its lane, so no two lanes look alike.
 * Each is the same pitted slab with its own top and underside blocks (see LithRenderer and the drops in Lith).
 */
public enum LithVariant {
    /** Plain pitted end stone, the common one. */
    BARE,
    /** A crown of small chorus (lanes ending in Chorus Groves or Margins). */
    GROVE,
    /** Studded with crystal shards (Crystal Shelf lanes). */
    SHELF,
    /** A shallow hollow of crying obsidian on top, wet with tears (Kelp Forest edges). */
    POOLED,
    /** Void Tendrils trailing from its underside (Void Kelp Forest). */
    KELP,
    /** Worn First carvings on its flanks (First Margin lanes). */
    CARVED,
    /** A broken purpur fragment stuck in it, half a city wall (Wastes, now and then). */
    RUIN,
    /** Craters, obsidian scars and sheared edges (deep Wastes). */
    POCKED;

    /** What one grown at a Mooring takes on, from the block under its Lodestone. */
    public static LithVariant of(net.minecraft.world.level.block.state.BlockState under) {
        if (under.is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK)) return SHELF;
        if (under.is(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN)) return POOLED;
        if (under.is(net.minecraft.world.level.block.Blocks.OBSIDIAN)) return POCKED;
        if (under.is(net.minecraft.world.level.block.Blocks.PURPUR_BLOCK)) return RUIN;
        if (under.is(net.minecraft.world.level.block.Blocks.END_STONE_BRICKS)) return CARVED;
        if (under.is(io.github.rowena151.endoverhaul.registry.ModWorldgen.TENDRIL_MAT.get())) return KELP;
        if (under.is(io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_WOOD.get())) return GROVE;
        return BARE;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static LithVariant byId(String id) {
        for (LithVariant v : values()) if (v.id().equals(id)) return v;
        return BARE;
    }
}

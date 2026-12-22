package io.github.rowena151.endoverhaul.dungeon;

import java.util.List;

/**
 * The looks an offshoot dungeon's arena is built in, one per theme family of the table ({@code dungeon_themes}): world
 * gen picks it from the ground the arena stands on (or the cave beside it), lays the family's own stone, layout and
 * dressing ({@code structure.ArenaDressing}), and writes the ground's biome id on the Trial Core, whose runs then only
 * take that biome's themes, so an arena and its fight always match. Pure: no Minecraft types.
 */
public enum ArenaStyle {
    /** Any ground no other family names: the plain worn arena. */
    WAYFARER("", false),
    CHAIN_FORGE("endoverhaul:obsidian_wastes", false),
    CHIME_WARREN("endoverhaul:crystal_hollow", true),
    DROWNED_CISTERN("endoverhaul:breath_fen", false),
    DROWNED_CURTAIN("endoverhaul:void_kelp_forest", false),
    FALLEN_SPIRE("endoverhaul:end_wastes", false),
    HIVE_SPIRE("endoverhaul:crystal_shelf", false),
    HOLLOW_PITH("endoverhaul:chorus_grove", false),
    LANTERN_CRYPT("endoverhaul:lantern_hollow", true),
    LONG_ROAD("endoverhaul:ribbons", false),
    SPOREHALL("endoverhaul:duskcap_forest", false),
    SUNKEN_RELIQUARY("endoverhaul:first_margin", false),
    UPTURNED("endoverhaul:inverted_shelf", true);

    private final String ground;
    private final boolean cave;

    ArenaStyle(String ground, boolean cave) {
        this.ground = ground;
        this.cave = cave;
    }

    /** The biome id whose themes this look belongs to ("" for the wayfarers' ruin: the fallback themes). */
    public String ground() {
        return ground;
    }

    /** Whether its ground is a cave biome: its arena stands on the island over or beside the cave. */
    public boolean cave() {
        return cave;
    }

    /** The look for a ground's biome id; the wayfarers' ruin for one no family names. */
    public static ArenaStyle of(String biome) {
        for (ArenaStyle s : values()) if (s != WAYFARER && s.ground.equals(biome)) return s;
        return WAYFARER;
    }

    /** The nearest of {@code caves} (nearest first) that has a look of its own, or null. */
    public static ArenaStyle cave(List<String> caves) {
        for (String c : caves) {
            ArenaStyle s = of(c);
            if (s.cave) return s;
        }
        return null;
    }
}

package io.github.rowena151.endoverhaul.first;

import java.util.Map;

/**
 * What the First give back for an item thrown into a Void Well (docs/07, "Offerings"), pure. Each energy-dense item
 * has a usual answer and a rarer one; generosity (time of day, horns, music, small gifts, an Aberrant laid to rest and
 * how the well has been treated) shifts the odds toward the rarer one, and there is always a small chance of nothing.
 * The End's own riches count too (ticket A, 2026-12-19): a Dragon Scale, a Hoard Crystal, a Shelf Crystal Cluster, an
 * End Crystal, an Eye of Ender. Items with no energy in them float back. There is no exchange rate shown anywhere:
 * the pattern is only here.
 */
public final class Offerings {
    private Offerings() {}

    public enum Response {
        /** Taken; nothing comes back. */
        NOTHING,
        /** Returned untouched: the item has no energy in it, or the First are not there. */
        FLOAT_BACK,
        /** The First go still and mourn; the item is returned. */
        MOURN,
        FIRST_LIQUID,
        THREE_FIRST_LIQUID,
        SEALED_FIRST_LIQUID,
        FRAGMENT,
        LOCATOR,
        /** An uncharged End Respawn Anchor (step 34). */
        ANCHOR,
        /** A First Trinket (the Dragon Scale's rarer answer). */
        TRINKET,
        /** A Bottled Void Mote (light for light: a Shelf Crystal Cluster, sometimes a small gift). */
        MOTE
    }

    /** One row of the table: the usual answer, the rarer one and its base chance. */
    public record Row(Response usual, Response sometimes, double chance) {}

    /** Odds that shape every answer (config {@code first.*}); {@code bottle} is the Bottle o' Enchanting's rarer chance. */
    public record Params(double nothing, double sometimes, double swing, double bottle) {
        public static final Params DEFAULT = new Params(0.05, 0.2, 0.15, 0.25);
    }

    /** The rarer chances of the End rows (config {@code firstTable.*RareChance}). */
    public record EndOdds(double scale, double hoard, double cluster, double endCrystal, double enderEye) {
        public static final EndOdds DEFAULT = new EndOdds(0.1, 0.25, 0.15, 0.2, 0.15);
    }

    /** By item id, with the default End odds. */
    public static Row row(String item, Params p) {
        return row(item, p, EndOdds.DEFAULT);
    }

    /** By item id. Resin is not in 1.21.1; its row waits for the port. */
    public static Row row(String item, Params p, EndOdds e) {
        return switch (item) {
            // The dragons' own: a shed scale of the thing that drove them out is buried gladly.
            case "endoverhaul:dragon_scale" -> new Row(Response.FRAGMENT, Response.TRINKET, e.scale());
            // Ten levels of experience set into stone: the First drink it.
            case "endoverhaul:hoard_crystal" -> new Row(Response.THREE_FIRST_LIQUID, Response.SEALED_FIRST_LIQUID, e.hoard());
            // Light for light.
            case "endoverhaul:shelf_crystal_cluster" -> new Row(Response.MOTE, Response.LOCATOR, e.cluster());
            case "minecraft:end_crystal" -> new Row(Response.FIRST_LIQUID, Response.SEALED_FIRST_LIQUID, e.endCrystal());
            case "minecraft:ender_eye" -> new Row(Response.NOTHING, Response.LOCATOR, e.enderEye());
            case "minecraft:ancient_debris" -> new Row(Response.FIRST_LIQUID, Response.LOCATOR, p.sometimes());
            case "minecraft:nether_star" -> new Row(Response.THREE_FIRST_LIQUID, Response.ANCHOR, p.sometimes());
            case "minecraft:netherite_ingot", "minecraft:netherite_scrap" -> new Row(Response.FRAGMENT, Response.LOCATOR, p.sometimes());
            case "minecraft:wither_skeleton_skull" -> new Row(Response.FRAGMENT, Response.FIRST_LIQUID, p.sometimes());
            case "minecraft:heart_of_the_sea" -> new Row(Response.SEALED_FIRST_LIQUID, Response.LOCATOR, p.sometimes());
            case "minecraft:experience_bottle" -> new Row(Response.NOTHING, Response.FIRST_LIQUID, p.bottle());
            case "minecraft:echo_shard" -> new Row(Response.MOURN, Response.MOURN, 0);
            default -> null;
        };
    }

    /**
     * The answer to {@code item}, from two uniform rolls in [0, 1) and a generosity in [-1, 1] (positive is kinder).
     * With no First at the well every item floats back.
     */
    public static Response respond(String item, double nothingRoll, double rarerRoll, double generosity, boolean firstPresent, Params p) {
        return respond(item, nothingRoll, rarerRoll, generosity, firstPresent, p, EndOdds.DEFAULT);
    }

    /** As {@link #respond(String, double, double, double, boolean, Params)}, with the End rows' odds. */
    public static Response respond(String item, double nothingRoll, double rarerRoll, double generosity, boolean firstPresent, Params p, EndOdds e) {
        Row r = row(item, p, e);
        if (r == null || !firstPresent) return Response.FLOAT_BACK;
        if (r.usual() == Response.MOURN) return Response.MOURN;
        double g = Math.max(-1, Math.min(1, generosity));
        if (nothingRoll < Math.max(0, p.nothing() * (1 - 0.5 * g))) return Response.NOTHING;
        double chance = Math.max(0, Math.min(1, r.chance() + p.swing() * g));
        return rarerRoll < chance ? r.sometimes() : r.usual();
    }

    /**
     * An Architectural Fragment given back (gates-say-what-they-are, 2026-12-19): the First's own stone, taken without a
     * price; now and then answered with a First Trinket. Its warmth is the well's (config {@code firstTable.fragment*}).
     */
    public static Response fragment(double roll, double trinketChance) {
        return roll < trinketChance ? Response.TRINKET : Response.NOTHING;
    }

    /**
     * What a well's age adds to the First's generosity (w5 ticket C): an old well's First are kinder by
     * {@code wellAges.oldGenerosity}; a border or common well's add nothing.
     */
    public static double ageGenerosity(io.github.rowena151.endoverhaul.lattice.FirstWellSites.Age age, double oldGenerosity) {
        return age == io.github.rowena151.endoverhaul.lattice.FirstWellSites.Age.OLD ? oldGenerosity : 0;
    }

    /** A small End gift (a tag, not this table): taken, and now and then answered with a mote. */
    public static Response small(double roll, double moteChance) {
        return roll < moteChance ? Response.MOTE : Response.NOTHING;
    }
}

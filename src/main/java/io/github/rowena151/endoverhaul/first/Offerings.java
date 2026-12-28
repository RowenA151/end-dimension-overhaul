package io.github.rowena151.endoverhaul.first;

/**
 * What the First give back for an item thrown into a Void Well (docs/07, "Offerings"), pure. Each energy-dense item
 * has a usual answer and a rarer one, at odds nothing shifts (Rowen, 2026-12-28), and there is a small chance of nothing.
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
        /** A Bottled Void Mote (light for light: a Shelf Crystal Cluster). */
        MOTE
    }

    /** One row of the table: the usual answer, the rarer one and its base chance. */
    public record Row(Response usual, Response sometimes, double chance) {}

    /** Odds that shape every answer (config {@code first.*}); {@code bottle} is the Bottle o' Enchanting's rarer chance. */
    public record Params(double nothing, double sometimes, double bottle) {
        public static final Params DEFAULT = new Params(0.05, 0.2, 0.25);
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

    /** The answer to {@code item}, from two uniform rolls in [0, 1). With no First at the well every item floats back. */
    public static Response respond(String item, double nothingRoll, double rarerRoll, boolean firstPresent, Params p) {
        return respond(item, nothingRoll, rarerRoll, firstPresent, p, EndOdds.DEFAULT);
    }

    /** As {@link #respond(String, double, double, boolean, Params)}, with the End rows' odds. */
    public static Response respond(String item, double nothingRoll, double rarerRoll, boolean firstPresent, Params p, EndOdds e) {
        Row r = row(item, p, e);
        if (r == null || !firstPresent) return Response.FLOAT_BACK;
        if (r.usual() == Response.MOURN) return Response.MOURN;
        if (nothingRoll < p.nothing()) return Response.NOTHING;
        return rarerRoll < r.chance() ? r.sometimes() : r.usual();
    }
}

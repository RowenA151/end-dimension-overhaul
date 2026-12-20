package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The guide book (Rowen, 2026-12-19: "add a guide book into the game"). In {@link EndOverhaulConfig}'s STARTUP spec
 * under {@code guide}.
 */
public final class GuideConfig {
    private GuideConfig() {}

    private static ModConfigSpec.BooleanValue GIVE_ON_FIRST_JOIN;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The Wayfarer's Guide to the End: an in-game book with a page for every End item, block and creature.").push("guide");
        GIVE_ON_FIRST_JOIN = b.comment("Whether each player is given the guide the first time they join a world (once per player; it is also crafted",
                "from a Book and an Ender Pearl).").define("giveOnFirstJoin", true);
        b.pop();
    }

    public static boolean giveOnFirstJoin() {
        try {
            return GIVE_ON_FIRST_JOIN == null || GIVE_ON_FIRST_JOIN.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }
}

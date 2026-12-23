package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** {@link io.github.rowena151.endoverhaul.pathing.DeadEnds}: how long a creature remembers that it can't walk to its foe. In {@link EndOverhaulConfig}'s spec under {@code deadEnds}. */
public final class DeadEndConfig {
    private DeadEndConfig() {}

    private static ModConfigSpec.IntValue AGAIN, PERCH;

    static void define(ModConfigSpec.Builder b) {
        b.push("deadEnds");
        AGAIN = b.comment("A creature that can't walk to where it wants to be looks through a thousand blocks to find that out. In the End it remembers that for this many ticks,",
                        "or until a block changes that could make a way (a quarter as long if its foe is not on a small perch but, say, across a gap). 0: it looks again every time, as in vanilla.")
                .defineInRange("searchAgainTicks", 200, 0, 1200);
        PERCH = b.comment("The largest perch (in blocks to stand on) that a whole crowd knows at once it has no way up to, wherever on it their foe walks.").defineInRange("perchBlocks", 48, 0, 1024);
        b.pop();
    }

    public static int searchAgain() {
        return get(AGAIN, 200);
    }

    public static int perchBlocks() {
        return get(PERCH, 48);
    }

    private static int get(ModConfigSpec.IntValue v, int otherwise) {
        try {
            return v == null ? otherwise : v.get();
        } catch (IllegalStateException e) {
            return otherwise;
        }
    }
}
